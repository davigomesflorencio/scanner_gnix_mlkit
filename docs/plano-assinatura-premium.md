# Plano: limite de usos grátis e assinatura Premium (Google Play Billing)

> Status: etapa 1 implementada (PR #60). Data: 2026-12-02.
>
> **Mudança de regra (etapa 2):** marca d'água e assinatura passam a exigir **login com Google** já para os 2 usos grátis (não só para comprar). O contador fica no Supabase por conta, então reinstalar não o zera; o Room é só cache. Isso substitui a seção 5.3 (brecha de reinstalação) e a regra "usar os 2 usos grátis não exige login" da seção 1.

## 1. Objetivo

- **Marca d'água** e **assinatura de PDF** passam a ter **2 usos gratuitos**.
- Depois disso, o usuário precisa assinar o plano **Premium mensal de R$ 5,00**, cobrado pelo **Google Play Billing**.
- **Comprar exige login** (Supabase Auth, que o app já tem). Usar os 2 usos grátis **não** exige login.
- Dados guardados em **Room** (local, funciona offline) e **Supabase** (conta do usuário, entre aparelhos).
- O produto será cadastrado por você no Play Console. A seção 8 tem o passo a passo e o que eu preciso saber dele.

## 2. Decisões em aberto (responder antes de começar)

| # | Pergunta | Sugestão |
|---|---|---|
| 1 | Os 2 usos são **2 para cada função** (2 marcas + 2 assinaturas) ou **2 no total**? | 2 por função, é o mais fácil de explicar na tela. |
| 2 | O que conta como "um uso"? | Só quando o PDF **é gerado com sucesso**. Abrir a tela, desenhar ou errar não gasta. |
| 3 | O que acontece se o usuário reinstalar para zerar os usos? | Aceitar no começo (seção 5.3) e, para quem está logado, sincronizar o contador com o Supabase. |
| 4 | Premium sem internet? | Sim, por um prazo de tolerância guardado no Room (sugestão: até a data de expiração + 3 dias). |
| 5 | Preço e teste grátis? | R$ 5,00/mês sem teste grátis. O preço exibido sempre vem do Play, nunca fixo no app. |

## 3. Onde o limite entra no app

Os dois pontos são onde o arquivo é de fato gerado, então só se consome o uso no sucesso:

| Função | Onde | Arquivo |
|---|---|---|
| Marca d'água | ramo de sucesso de `addWatermark` | `presentation/screens/viewModel/WatermarkPdfViewModel.kt` |
| Assinatura | `PdfSaveResult.Success` do botão de confirmar | `presentation/screens/allPdf/NativePdfViewer.kt` (usa `PdfBoxManager.saveWithPdfBox`) |

A **verificação antes** de executar (pode usar?) fica no mesmo lugar, antes de começar o trabalho. Se não puder, abre a tela de assinatura (Paywall) em vez de gerar o PDF.

Também vale mostrar o saldo cedo: um selo "1 de 2" nos ícones Watermark e Sign PDF da Home.

## 4. Arquitetura

```
presentation   PaywallScreen / PaywallViewModel      AccountScreen (status do plano)
                      │
domain         UsageRepository      EntitlementRepository      BillingRepository (interface)
                      │                    │                           │
data           Room (usos, cache)    Room + Supabase           Play Billing Library
                      └──────── sync ───── Supabase (Postgres + Edge Functions)
```

Segue o padrão que o app já usa: interface em `domain/repository`, implementação em `data/repository`, view model recebendo a interface (como `AuthViewModel` + `AuthRepository`), o que permite testar com fakes.

### 4.1 Domínio (novo)

```kotlin
enum class Feature(val freeUses: Int) { WATERMARK(2), SIGNATURE(2) }

interface UsageRepository {
    fun remaining(feature: Feature): Flow<Int>      // ilimitado vira Int.MAX_VALUE
    suspend fun canUse(feature: Feature): Boolean   // premium ativo OU saldo > 0
    suspend fun registerUse(feature: Feature)       // chamado só após sucesso; não gasta se premium
}

interface EntitlementRepository {
    val isPremium: Flow<Boolean>
    suspend fun refresh()                            // Play + Supabase
}

interface BillingRepository {
    suspend fun loadPlan(): PlanDetails?             // preço vindo do Play
    suspend fun purchase(activity: Activity, userId: String): PurchaseResult
    suspend fun restore(): List<PurchaseInfo>
}
```

### 4.2 Room (novo)

Dependências: `androidx.room` (runtime, ktx, compiler via KSP). **Verificar na hora** a combinação KSP x AGP 9.0 x Kotlin 2.2.21 antes de escolher as versões.

```kotlin
@Entity(tableName = "usage", primaryKeys = ["feature"])
data class UsageEntity(val feature: String, val used: Int, val updatedAt: Long)

@Entity(tableName = "entitlement")
data class EntitlementEntity(
    @PrimaryKey val id: Int = 0,          // linha única
    val active: Boolean,
    val productId: String?,
    val expiresAt: Long?,                  // epoch ms, vindo do servidor
    val verifiedAt: Long,                  // última checagem no servidor
    val userId: String?,
)
```

### 4.3 Supabase (novo)

Hoje o projeto só usa o módulo `auth-kt`. Adicionar, pelo mesmo BOM (`bom = 3.4.1`), os módulos `postgrest-kt` e `functions-kt`.

```sql
create table public.usage (
  user_id uuid references auth.users on delete cascade,
  feature text check (feature in ('WATERMARK','SIGNATURE')),
  used int not null default 0,
  updated_at timestamptz not null default now(),
  primary key (user_id, feature)
);

create table public.subscriptions (
  user_id uuid references auth.users on delete cascade,
  product_id text not null,
  purchase_token text not null unique,
  state text not null,                 -- ACTIVE, GRACE, ON_HOLD, CANCELED, EXPIRED
  expires_at timestamptz,
  auto_renewing boolean,
  updated_at timestamptz not null default now(),
  primary key (user_id, product_id)
);

alter table public.usage enable row level security;
alter table public.subscriptions enable row level security;

-- o usuário lê e grava só os próprios usos
create policy usage_own on public.usage for all
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- o usuário só LÊ a assinatura; quem escreve é a Edge Function (service role)
create policy subs_read_own on public.subscriptions for select
  using (user_id = auth.uid());
```

## 5. Regras de negócio e anti-abuso

### 5.1 Contagem

`canUse` = Premium ativo **ou** `used < freeUses`. `registerUse` só roda depois do sucesso e é uma única transação no Room.

### 5.2 Premium

O app trata como Premium se: (a) o Room tem `active = true` e `expiresAt` + tolerância no futuro **ou** (b) o Play devolve uma compra ativa em `queryPurchasesAsync(SUBS)` para o `productId` do plano.

### 5.3 Reinstalação

Quem só usa o app local zera o contador desinstalando. Estratégia em duas etapas:
1. **Início:** aceitar essa brecha (custo baixo, e é o comportamento comum de apps com cota grátis).
2. **Depois:** quando o usuário faz login, o app envia o contador ao Supabase e passa a usar `max(local, servidor)`. Quem está logado não consegue mais zerar.

Fazer login obrigatório para os usos grátis fecharia a brecha, mas contraria o requisito de login só para comprar.

## 6. Fluxo de compra

```mermaid
sequenceDiagram
    participant U as Usuário
    participant A as App
    participant P as Google Play
    participant S as Supabase (Edge Function)
    U->>A: tenta usar a função sem saldo
    A->>U: Paywall (saldo 0, preço vindo do Play)
    U->>A: Assinar
    alt sem login
        A->>U: tela de login (Routes.SignIn) e volta ao Paywall
    end
    A->>P: launchBillingFlow(obfuscatedAccountId = id do usuário)
    P-->>A: onPurchasesUpdated (purchaseToken)
    A->>S: enviar purchaseToken
    S->>P: verificar a compra (API do Google Play Developer)
    S-->>A: assinatura ativa (grava em subscriptions)
    A->>P: acknowledgePurchase (se o servidor não confirmar)
    A->>A: grava entitlement no Room, libera a função
```

Pontos importantes:
- **Confirmar (acknowledge) a compra em até 3 dias**, senão o Google reembolsa e cancela automaticamente.
- **`setObfuscatedAccountId`** com o id do usuário do Supabase liga a compra à conta (e permite recuperar em outro aparelho).
- **Restaurar compras:** `queryPurchasesAsync` ao abrir o app e um botão "Restaurar" no Paywall.
- **Compras pendentes** (`PENDING`): mostrar "pagamento em análise" e não liberar até virar `PURCHASED`.
- **Reconexão:** `BillingClient` com `enableAutoServiceReconnection()` e `enablePendingPurchases(...)`.
- **Atualizações do servidor:** uma Edge Function recebe as notificações do Google (RTDN via Pub/Sub) e mantém `subscriptions` em dia (renovação, cancelamento, pausa, expiração, estorno).

### Biblioteca

Play Billing Library **9.1.0** (última listada nas notas de versão consultadas, de 2026-06-18; confirmar a mais recente na hora). O projeto atende os requisitos: `compileSdk = 36` e `minSdk = 34`.

Para assinaturas, o `ProductDetailsParams` precisa do **`offerToken`** do plano base escolhido. O preço mostrado vem de `ProductDetails`, nunca é fixo no app.

## 7. Telas e textos

- **Paywall** (nova rota `Routes.Paywall`): título, quantos usos restam, cartão do plano com o preço do Play ("R$ 5,00 / mês"), lista curta de benefícios, botões **Assinar** e **Restaurar compras**, aviso de renovação automática e como cancelar (obrigatório pelas regras do Google Play), links para Termos e Privacidade (já existem no app).
- **Home:** selo de saldo nos ícones Watermark e Sign PDF.
- **Conta:** novo bloco "Plano" (Grátis com saldo restante, ou Premium com a data de renovação) e **Gerenciar assinatura**, que abre `https://play.google.com/store/account/subscriptions?sku=<produto>&package=com.davi.dev.scannermlkit`.
- **Login:** a tela existente. Depois do login volta ao Paywall.

## 8. Play Console: o que cadastrar

1. **Conta de pagamentos (merchant)** ativa e perfil de pagamentos completo.
2. **Subir o app** (build assinado) em uma faixa de teste, pelo menos **Teste interno**. Sem isso o Play não libera a compra de teste.
3. **Monetizar > Produtos > Assinaturas > Criar assinatura**:
   - ID do produto: `premium_monthly` (não dá para mudar depois).
   - Plano base: `monthly`, renovação automática, período **1 mês**.
   - Preço: **R$ 5,00** (o Play converte para os outros países).
   - Período de carência (grace period) e retenção da conta (account hold): ativar, para recuperar cobranças que falham.
4. **Testadores de licença** (Configurações > Testes de licença): colocar as contas de teste para comprar sem cobrança.
5. **API de acesso**: criar uma conta de serviço no Google Cloud, vincular ao Play Console (Configurações > Acesso à API) e dar permissão para ver dados financeiros e gerenciar pedidos. Essa credencial fica **só nas Edge Functions**, nunca no app.
6. **Notificações em tempo real (RTDN)**: criar um tópico Pub/Sub, apontar no Play Console (Monetizar > Configuração de monetização) e fazer a Edge Function ser o destino.
7. **Política e Data Safety:** atualizar o formulário de segurança de dados (identificadores de usuário e histórico de compras) e a Política de Privacidade.

> **O que eu preciso de você:** o ID final do produto e do plano base, depois de criados. Taxa do Google e impostos reduzem o valor líquido dos R$ 5,00; conferir a taxa vigente no Play Console antes de fechar o preço.

## 9. Testes

- **Unitários (JUnit + Robolectric, como os atuais):** `UsageRepository` (consome só no sucesso, não consome se Premium, não passa de zero), `EntitlementRepository` (tolerância, expiração), view models do Paywall e dos pontos de bloqueio, com **fakes** de `BillingRepository` e do Supabase.
- **Room:** testes de DAO em memória (migração incluída quando o esquema mudar).
- **Edge Functions:** testes com respostas simuladas da API do Google (ativa, em carência, cancelada, expirada, token inválido).
- **Manuais:** faixa de teste interna + testadores de licença; em teste a assinatura mensal renova em poucos minutos, o que permite ver renovação, cancelamento e expiração rápido. Cobrir: compra, cancelamento, compra pendente, restaurar, sem internet, outro aparelho com a mesma conta.

## 10. Entrega em etapas (um PR por etapa)

| # | PR | Resultado |
|---|---|---|
| 1 | **Room + limite local**: `Feature`, `UsageRepository`, bloqueio na marca d'água e na assinatura, Paywall provisório (sem compra), selos na Home, testes | Os 2 usos grátis já funcionam e o bloqueio aparece |
| 2 | **Supabase**: tabelas e RLS, `postgrest-kt`, sincronização do contador para quem está logado | Quem faz login não zera reinstalando |
| 3 | **Play Billing no app**: `BillingRepository`, carregar plano, fluxo de compra, login obrigatório antes de comprar, restaurar, confirmar compra | Compra funcionando na faixa de teste |
| 4 | **Verificação no servidor**: Edge Function de verificação e RTDN, tabela `subscriptions`, `EntitlementRepository` com tolerância offline | Premium confiável e sempre atualizado |
| 5 | **Conta e acabamento**: bloco "Plano" na Conta, gerenciar assinatura, textos legais, métricas | Pronto para publicar |

A etapa 1 é independente do Play Console e pode começar já.

## 11. Riscos

- **Brecha de reinstalação** (seção 5.3): mitigada na etapa 2, não eliminada para quem nunca faz login.
- **Premium falso no aparelho:** sem verificação no servidor, quem adultera o app libera o Premium para si. Aceitável nas etapas 1–3; a etapa 4 resolve antes de divulgar.
- **Compra confirmada tarde:** reembolso automático em 3 dias. Mitigação: confirmar logo após validar e reprocessar pendências ao abrir o app.
- **Mudança de regra no meio:** quem já tem PDFs com marca ou assinatura não é afetado; o limite vale só para novos usos.
- **Impostos e taxa do Google** sobre os R$ 5,00: conferir antes de definir o preço.
- **KSP/Room com AGP 9.0:** checar compatibilidade antes de adicionar (seção 4.2).
