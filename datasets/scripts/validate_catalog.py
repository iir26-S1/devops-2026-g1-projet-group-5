import csv
import sys
from pathlib import Path
from urllib.parse import urlparse

AUTHORITATIVE_SKILLS = {
    "Docker",
    "Kubernetes",
    "CI/CD Pipelines",
    "Linux Administration",
    "Terraform",
    "Cloud Infrastructure",
    "Networking & Security",
    "Microservices Architecture",
    "Cost Optimization",
    "Java / Spring Boot",
    "Angular / TypeScript",
    "Relational Databases / SQL",
    "REST API Design",
    "Git & Testing",
}

VALID_DIFFICULTIES = {"BEGINNER", "INTERMEDIATE", "ADVANCED"}
VALID_TYPES = {"COURSE", "DOCUMENTATION", "VIDEO", "WORKSHOP"}
VALID_ACCESS_TYPES = {"FREE", "SUBSCRIPTION", "PAID"}
VALID_BLOOM_LEVELS = {"L1_REMEMBER", "L2_UNDERSTAND", "L3_APPLY", "L4_ANALYZE", "L5_EVALUATE"}
VALID_PREREQ_LEVELS = {"NONE", "FOUNDATIONAL", "ADVANCED"}
REQUIRED_FIELDS = [
    "id",
    "title",
    "provider",
    "url",
    "description",
    "difficulty",
    "type",
    "access_type",
    "estimated_hours",
    "target_skills",
]


def validate_catalog(csv_path: Path) -> bool:
    if not csv_path.exists():
        print(f"Error: Catalog file not found: {csv_path}", file=sys.stderr)
        return False

    errors: list[str] = []
    seen_ids: set[int] = set()
    seen_urls: set[str] = set()
    skill_coverage: dict[str, set[str]] = {skill: set() for skill in AUTHORITATIVE_SKILLS}
    total_rows = 0

    with csv_path.open(mode="r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        if not reader.fieldnames:
            print("Error: Empty or unreadable CSV header", file=sys.stderr)
            return False

        missing_fields = set(REQUIRED_FIELDS) - set(reader.fieldnames)
        if missing_fields:
            print(f"Error: Missing required columns: {missing_fields}", file=sys.stderr)
            return False

        for row_idx, row in enumerate(reader, start=2):
            total_rows += 1
            row_id_raw = row.get("id", "").strip()
            try:
                row_id = int(row_id_raw)
                if row_id in seen_ids:
                    errors.append(f"Row {row_idx}: Duplicate ID {row_id}")
                seen_ids.add(row_id)
            except ValueError:
                errors.append(f"Row {row_idx}: Invalid integer ID: '{row_id_raw}'")

            title = row.get("title", "").strip()
            if not title:
                errors.append(f"Row {row_idx}: Empty title")

            url = row.get("url", "").strip()
            parsed_url = urlparse(url)
            if parsed_url.scheme not in {"http", "https"} or not parsed_url.netloc:
                errors.append(f"Row {row_idx}: Malformed URL '{url}'")
            if url in seen_urls:
                errors.append(f"Row {row_idx}: Duplicate URL '{url}'")
            seen_urls.add(url)

            diff = row.get("difficulty", "").strip()
            if diff not in VALID_DIFFICULTIES:
                errors.append(f"Row {row_idx}: Invalid difficulty '{diff}'")

            rtype = row.get("type", "").strip()
            if rtype not in VALID_TYPES:
                errors.append(f"Row {row_idx}: Invalid type '{rtype}'")

            atype = row.get("access_type", "").strip()
            if atype not in VALID_ACCESS_TYPES:
                errors.append(f"Row {row_idx}: Invalid access_type '{atype}'")

            hours_raw = row.get("estimated_hours", "").strip()
            try:
                hours = int(hours_raw)
                if hours <= 0:
                    errors.append(f"Row {row_idx}: Non-positive estimated_hours '{hours}'")
            except ValueError:
                errors.append(f"Row {row_idx}: Invalid estimated_hours: '{hours_raw}'")

            skills_raw = row.get("target_skills", "").strip()
            if not skills_raw:
                errors.append(f"Row {row_idx}: No target skills specified")
            else:
                skills = [s.strip() for s in skills_raw.split(";") if s.strip()]
                for s in skills:
                    if s not in AUTHORITATIVE_SKILLS:
                        errors.append(f"Row {row_idx}: Unknown skill '{s}'")
                    else:
                        if diff in VALID_DIFFICULTIES:
                            skill_coverage[s].add(diff)

            if "bloom_level" in reader.fieldnames:
                bloom = row.get("bloom_level", "").strip()
                if bloom not in VALID_BLOOM_LEVELS:
                    errors.append(f"Row {row_idx}: Invalid bloom_level '{bloom}'")

                prereq_lvl = row.get("prerequisite_level", "").strip()
                if prereq_lvl not in VALID_PREREQ_LEVELS:
                    errors.append(f"Row {row_idx}: Invalid prerequisite_level '{prereq_lvl}'")

                try:
                    conf = float(row.get("bloom_confidence", "0"))
                    if not (0.0 <= conf <= 1.0):
                        errors.append(f"Row {row_idx}: bloom_confidence out of range: {conf}")
                except ValueError:
                    errors.append(f"Row {row_idx}: Invalid bloom_confidence '{row.get('bloom_confidence')}'")

                if not row.get("prerequisite_skills", "").strip():
                    errors.append(f"Row {row_idx}: Empty prerequisite_skills")

    if errors:
        print(f"Validation failed with {len(errors)} error(s):", file=sys.stderr)
        for err in errors[:20]:
            print(f"  - {err}", file=sys.stderr)
        if len(errors) > 20:
            print(f"  ... and {len(errors) - 20} more errors", file=sys.stderr)
        return False

    print(f"Validation successful: {total_rows} courses verified.")
    print("Competency tier coverage (BEGINNER / INTERMEDIATE / ADVANCED):")
    missing_tiers = 0
    for skill, tiers in sorted(skill_coverage.items()):
        status = "OK" if len(tiers) == 3 else "INCOMPLETE"
        if len(tiers) < 3:
            missing_tiers += 1
        tiers_str = ", ".join(sorted(tiers)) if tiers else "NONE"
        print(f"  - {skill:<30}: [{status}] ({tiers_str})")

    if missing_tiers > 0:
        print(f"Warning: {missing_tiers} skill(s) do not cover all 3 difficulty tiers.", file=sys.stderr)

    return True


if __name__ == "__main__":
    catalog_path = Path(__file__).resolve().parent.parent / "raw_courses.csv"
    if len(sys.argv) > 1:
        catalog_path = Path(sys.argv[1])
    success = validate_catalog(catalog_path)
    sys.exit(0 if success else 1)

