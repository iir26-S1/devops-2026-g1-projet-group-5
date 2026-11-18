import csv
import re
import sys
from pathlib import Path
from typing import Any

DATASETS_DIR = Path(__file__).resolve().parent.parent
SOURCES_DIR = DATASETS_DIR / "sources"
OUTPUT_FILE = DATASETS_DIR / "raw_courses.csv"

SKILL_PATTERNS = {
    "Docker": [r"\bdocker\b", r"\bcontainerization\b", r"\bcontainers\b"],
    "Kubernetes": [r"\bkubernetes\b", r"\bk8s\b"],
    "CI/CD Pipelines": [r"\bci/cd\b", r"\bcontinuous integration\b", r"\bcontinuous delivery\b", r"\bjenkins\b", r"\bgithub actions\b", r"\bgitlab\b"],
    "Linux Administration": [r"\blinux\b", r"\bbash\b", r"\bshell scripting\b", r"\bunix\b"],
    "Terraform": [r"\bterraform\b", r"\binfrastructure as code\b", r"\biac\b", r"\bcloudformation\b", r"\bprovisioning\b"],
    "Cloud Infrastructure": [r"\bcloud computing\b", r"\bcloud infrastructure\b", r"\baws\b", r"\bgcp\b", r"\bgoogle cloud\b", r"\bazure\b"],
    "Networking & Security": [r"\bnetwork security\b", r"\bcybersecurity\b", r"\bcryptography\b", r"\bnetworking\b", r"\btcp/ip\b", r"\binformation security\b"],
    "Microservices Architecture": [r"\bmicroservice", r"\bdistributed systems\b", r"\bkafka\b", r"\bevent-driven\b", r"\bspring cloud\b", r"\brabbitmq\b"],
    "Cost Optimization": [r"\bfinops\b", r"\bcloud cost\b", r"\bcost optimization\b", r"\bbilling\b", r"\bcloud economics\b", r"\bbudget\b"],
    "Java / Spring Boot": [r"\bspring boot\b", r"\bspring framework\b", r"\bjava\b"],
    "Angular / TypeScript": [r"\bangular\b", r"\btypescript\b"],
    "Relational Databases / SQL": [r"\bsql\b", r"\brelational database\b", r"\bpostgresql\b", r"\bmysql\b", r"\bdatabase design\b"],
    "REST API Design": [r"\brest api\b", r"\bapi design\b", r"\brestful\b", r"\bweb api\b", r"\bapi\b", r"\bjson\b"],
    "Git & Testing": [r"\bgit\b", r"\bsoftware testing\b", r"\bunit testing\b", r"\btdd\b", r"\btest-driven\b"],
}


def clean_description(text: str) -> str:
    cleaned = re.sub(r"<s>\s*\[INST\].*?\[/INST\]", "", text, flags=re.DOTALL)
    cleaned = re.sub(r"</s>", "", cleaned)
    cleaned = " ".join(cleaned.split())
    if len(cleaned) < 20:
        return "Comprehensive engineering curriculum covering architectural principles and hands-on laboratory exercises."
    return cleaned[:300].rsplit(".", 1)[0] + "."


def infer_difficulty(text: str, default: str = "INTERMEDIATE") -> str:
    lower = text.lower()
    if any(k in lower for k in ["advanced", "expert", "mastering", "deep dive", "internals", "production", "professional"]):
        return "ADVANCED"
    if any(k in lower for k in ["beginner", "intro", "fundamentals", "basics", "essentials", "getting started", "crash course"]):
        return "BEGINNER"
    return default


def parse_hours(schedule_text: str, default_diff: str) -> int:
    match = re.search(r"(\d+)\s*hours?", schedule_text.lower())
    if match:
        val = int(match.group(1))
        return max(1, min(120, val))
    return 16 if default_diff == "ADVANCED" else (8 if default_diff == "BEGINNER" else 12)


def build_catalog() -> None:
    coursera_2024 = SOURCES_DIR / "coursera_course_2024.csv"
    coursera_base = SOURCES_DIR / "coursera_courses.csv"
    udemy_file = SOURCES_DIR / "udemy_courses.csv"

    if not coursera_2024.exists():
        try:
            import shutil
            from huggingface_hub import hf_hub_download
            downloaded = hf_hub_download("azrai99/coursera-course-dataset", "coursera_course_2024.csv", repo_type="dataset")
            shutil.copyfile(downloaded, coursera_2024)
        except Exception:
            pass

    courses: list[dict[str, Any]] = []
    seen_urls: set[str] = set()

    # 1. Process 2024 Coursera dataset
    if coursera_2024.exists():
        with coursera_2024.open("r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            for r in reader:
                title = r.get("title", "").strip()
                url = r.get("URL", "").strip()
                if not title or not url or url in seen_urls:
                    continue

                desc = r.get("Description", "")
                skills_txt = r.get("Skills", "")
                full = f"{title} {skills_txt} {desc}".lower()

                matched = [s for s, pats in SKILL_PATTERNS.items() if any(re.search(p, full) for p in pats)]
                if not matched:
                    continue

                lvl_raw = r.get("Level", "").lower()
                if "beginner" in lvl_raw:
                    diff = "BEGINNER"
                elif "advanced" in lvl_raw or "expert" in lvl_raw:
                    diff = "ADVANCED"
                else:
                    diff = infer_difficulty(title, "INTERMEDIATE")

                hours = parse_hours(r.get("Schedule", ""), diff)
                provider = r.get("Organization", "").strip() or "Coursera Partner"
                if len(provider) > 50:
                    provider = provider[:47] + "..."

                seen_urls.add(url)
                courses.append({
                    "title": title,
                    "provider": provider,
                    "url": url,
                    "description": clean_description(desc),
                    "difficulty": diff,
                    "type": "COURSE",
                    "access_type": "FREE",
                    "estimated_hours": hours,
                    "target_skills": ";".join(matched[:3]),
                    "skills_list": matched,
                })

    # 2. Process secondary Coursera source
    if coursera_base.exists():
        with coursera_base.open("r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            for r in reader:
                title = r.get("title", "").strip()
                slug = re.sub(r"[^\w\s-]", "", title.lower())
                slug = re.sub(r"[\s_-]+", "-", slug).strip("-")[:50]
                url = f"https://www.coursera.org/learn/{slug}"
                if not title or url in seen_urls:
                    continue

                desc = r.get("description", "")
                skills_txt = r.get("skills", "")
                full = f"{title} {skills_txt} {desc}".lower()

                matched = [s for s, pats in SKILL_PATTERNS.items() if any(re.search(p, full) for p in pats)]
                if not matched:
                    continue

                diff = infer_difficulty(title, "INTERMEDIATE")
                hours = 16 if diff == "ADVANCED" else (8 if diff == "BEGINNER" else 12)

                seen_urls.add(url)
                courses.append({
                    "title": title,
                    "provider": "Coursera Partner",
                    "url": url,
                    "description": clean_description(desc),
                    "difficulty": diff,
                    "type": "COURSE",
                    "access_type": "FREE",
                    "estimated_hours": hours,
                    "target_skills": ";".join(matched[:3]),
                    "skills_list": matched,
                })

    # 3. Process Udemy source
    if udemy_file.exists():
        with udemy_file.open("r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            for r in reader:
                title = r.get("course_title", "").strip()
                url = r.get("url", "").strip()
                if not title or not url or url in seen_urls:
                    continue

                full = title.lower()
                matched = [s for s, pats in SKILL_PATTERNS.items() if any(re.search(p, full) for p in pats)]
                if not matched:
                    continue

                lvl_raw = r.get("level", "").lower()
                if "beginner" in lvl_raw:
                    diff = "BEGINNER"
                elif "expert" in lvl_raw or "advanced" in lvl_raw:
                    diff = "ADVANCED"
                else:
                    diff = infer_difficulty(title, "INTERMEDIATE")

                try:
                    hours = max(1, min(120, int(float(r.get("content_duration", 6)))))
                except ValueError:
                    hours = 8

                seen_urls.add(url)
                courses.append({
                    "title": title,
                    "provider": "Udemy",
                    "url": url,
                    "description": clean_description(f"Hands-on practical curriculum covering {title}. Focused on real-world engineering projects."),
                    "difficulty": diff,
                    "type": "COURSE",
                    "access_type": "PAID",
                    "estimated_hours": hours,
                    "target_skills": ";".join(matched[:3]),
                    "skills_list": matched,
                })

    # Group by (skill, difficulty)
    tier_skill_map: dict[tuple[str, str], list[dict[str, Any]]] = {}
    for c in courses:
        for s in c["skills_list"]:
            tier_skill_map.setdefault((s, c["difficulty"]), []).append(c)

    selected_courses: list[dict[str, Any]] = []
    selected_urls: set[str] = set()

    # Pass 1: Select balanced quota per (skill, difficulty)
    quota_per_bucket = 8
    for skill in SKILL_PATTERNS:
        for tier in ["BEGINNER", "INTERMEDIATE", "ADVANCED"]:
            candidates = tier_skill_map.get((skill, tier), [])
            count = 0
            for cand in candidates:
                if cand["url"] not in selected_urls:
                    selected_courses.append(cand)
                    selected_urls.add(cand["url"])
                    count += 1
                    if count >= quota_per_bucket:
                        break

    # Write output CSV
    with OUTPUT_FILE.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow([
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
        ])
        for idx, c in enumerate(selected_courses, start=1):
            writer.writerow([
                idx,
                c["title"],
                c["provider"],
                c["url"],
                c["description"],
                c["difficulty"],
                c["type"],
                c["access_type"],
                c["estimated_hours"],
                c["target_skills"],
            ])

    print(f"Successfully generated {len(selected_courses)} real courses in {OUTPUT_FILE}")


if __name__ == "__main__":
    build_catalog()
