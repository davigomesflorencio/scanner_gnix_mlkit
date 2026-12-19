#!/usr/bin/env python3
"""Generate a Markdown PR comment from JaCoCo XML coverage report."""

import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPORT_PATH = Path("app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml")
MIN_COVERAGE = 70.0
MARKER = "<!-- jacoco-coverage-comment -->"

EXCLUDED_PATTERNS = [
    r"ComposableSingletons",
    r"_Impl",
    r"\$\$",
    r"\$",
    r"MainActivity",
    r"presentation/components/camera/",
    r"PlayBillingRepository",
    r"SupabaseAuthRepository",
    r"UpdateChecker",
    r"BarcodeAnalizer",
    r"ScannerDocumentKt",
    r"ScannerQrCodeKt",
    r"ScannerDocumentViewModel",
    r"presentation/theme/",
    r"presentation/navigation/Routes",
    r"presentation/navigation/AppNavHost",
    r"presentation/screens/home/HomeKt",
    r"presentation/screens/home/PDFItem",
    r"presentation/screens/home/ImagePdfPreview",
    r"presentation/screens/history/HistoryScreen",
    r"presentation/screens/allPdf/",
    r"presentation/screens/viewDocumentPdf/",
    r"presentation/screens/selectDocumentPdf/",
    r"presentation/components/PdfOptionsButton",
    r"presentation/components/PDFSimpleItem",
    r"presentation/screens/mergePdf/PDFItemMerged",
    r"presentation/screens/splitPdf/SplitPdfScreen",
    r"presentation/screens/protectPdf/ProtectPdfScreen",
    r"presentation/screens/compressPdf/CompressPdfScreen",
    r"presentation/screens/watermarkPdf/WatermarkPdfScreen",
    r"presentation/components/appBar/",
    r"presentation/components/PdfOperationAnimation",
    r"presentation/screens/signaturepad/SignaturePadScreen",
]


def is_excluded(class_name: str) -> bool:
    return any(re.search(pattern, class_name) for pattern in EXCLUDED_PATTERNS)


def changed_source_files(base_ref: str) -> set[str]:
    if not base_ref:
        return set()
    try:
        out = subprocess.check_output(
            ["git", "diff", "--name-only", f"origin/{base_ref}...HEAD"],
            text=True,
            stderr=subprocess.DEVNULL,
        )
        return {line.strip() for line in out.splitlines() if line.strip()}
    except Exception:
        return set()


def parse_report() -> tuple[list[tuple[str, str, int, int, float]], int, int]:
    tree = ET.parse(REPORT_PATH)
    root = tree.getroot()

    classes: list[tuple[str, str, int, int, float]] = []
    total_cov = 0
    total_lines = 0

    for pkg in root.findall("package"):
        pkg_name = pkg.attrib["name"]
        for cls in pkg.findall("class"):
            cls_name = cls.attrib["name"]
            if is_excluded(cls_name):
                continue
            line_counter = next(
                (c for c in cls.findall("counter") if c.attrib["type"] == "LINE"),
                None,
            )
            if line_counter is None:
                continue
            cov = int(line_counter.attrib["covered"])
            mis = int(line_counter.attrib["missed"])
            tot = cov + mis
            if tot == 0:
                continue
            pct = (cov / tot) * 100.0
            source_file = cls.attrib.get("sourcefilename", "")
            rel_source = f"app/src/main/java/{pkg_name}/{source_file}" if source_file else ""
            classes.append((cls_name.replace("/", "."), rel_source, cov, tot, pct))
            total_cov += cov
            total_lines += tot

    return classes, total_cov, total_lines


def main() -> int:
    if not REPORT_PATH.exists():
        print(f"Report not found: {REPORT_PATH}", file=sys.stderr)
        return 1

    base_ref = os.environ.get("GITHUB_BASE_REF", "")
    changed_files = changed_source_files(base_ref)

    classes, total_cov, total_lines = parse_report()
    project_pct = (total_cov / total_lines * 100.0) if total_lines else 0.0

    pr_classes = [c for c in classes if c[1] in changed_files]
    pr_cov = sum(c[2] for c in pr_classes)
    pr_lines = sum(c[3] for c in pr_classes)
    pr_pct = (pr_cov / pr_lines * 100.0) if pr_lines else None

    passed = sorted([c for c in classes if c[4] >= MIN_COVERAGE], key=lambda x: x[4], reverse=True)
    failed = sorted([c for c in classes if c[4] < MIN_COVERAGE], key=lambda x: x[4])

    lines = [
        MARKER,
        "## 📊 Relatório de Cobertura de Testes (JaCoCo)",
        "",
        "| Escopo | Cobertura | Linhas | Meta |",
        "| :--- | :---: | :---: | :---: |",
        f"| **Projeto (classes verificadas)** | **{project_pct:.1f}%** | {total_cov}/{total_lines} | >= {MIN_COVERAGE:.0f}% |",
    ]

    if pr_pct is not None:
        pr_status = "✅" if pr_pct >= MIN_COVERAGE else "❌"
        lines.append(
            f"| **Classes alteradas no PR** | {pr_status} **{pr_pct:.1f}%** | {pr_cov}/{pr_lines} | >= {MIN_COVERAGE:.0f}% |"
        )
    else:
        lines.append("| **Classes alteradas no PR** | — | Nenhuma classe verificada alterada | — |")

    lines.extend(["", f"### ❌ Abaixo de {MIN_COVERAGE:.0f}% ({len(failed)})"])
    if failed:
        for name, _, cov, tot, pct in failed:
            lines.append(f"- `{name}` — **{pct:.1f}%** ({cov}/{tot})")
    else:
        lines.append(f"Nenhuma classe abaixo de {MIN_COVERAGE:.0f}% 🎉")

    lines.extend(
        [
            "",
            f"<details>",
            f"<summary>✅ Classes aprovadas (>= {MIN_COVERAGE:.0f}%): {len(passed)}</summary>",
            "",
        ]
    )
    for name, _, cov, tot, pct in passed:
        lines.append(f"- `{name}` — **{pct:.1f}%** ({cov}/{tot})")
    lines.extend(["", "</details>"])

    output_path = Path(os.environ.get("COVERAGE_COMMENT_FILE", "coverage-comment.md"))
    output_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Wrote {output_path} ({len(passed)} passed, {len(failed)} failed, project {project_pct:.1f}%)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
