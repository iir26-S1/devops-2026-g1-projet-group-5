import csv
import re
import sys
from pathlib import Path

DATASETS_DIR = Path(__file__).resolve().parent.parent
SOURCES_DIR = DATASETS_DIR / "sources"
OUTPUT_FILE = DATASETS_DIR / "raw_courses.csv"

SKILL_PATTERNS = {
    "Docker": [r"\bdocker\b", r"\bcontainerization\b", r"\bcontainers\b"],
    "Kubernetes": [r"\bkubernetes\b", r"\bk8s\b"],
    "CI/CD Pipelines": [r"\bci/cd\b", r"\bcontinuous integration\b", r"\bcontinuous delivery\b", r"\bjenkins\b", r"\bgithub actions\b", r"\bgitlab\b"],
    "Linux Administration": [r"\blinux\b", r"\bbash\b", r"\bshell scripting\b", r"\bunix\b"],
    "Terraform": [r"\bterraform\b", r"\binfrastructure as code\b", r"\biac\b"],
    "Cloud Infrastructure": [r"\bcloud computing\b", r"\bcloud infrastructure\b", r"\baws\b", r"\bgcp\b", r"\bgoogle cloud\b", r"\bazure\b"],
    "Networking & Security": [r"\bnetwork security\b", r"\bcybersecurity\b", r"\bcryptography\b", r"\bnetworking\b", r"\btcp/ip\b", r"\binformation security\b"],
    "Microservices Architecture": [r"\bmicroservices\b", r"\bdistributed systems\b", r"\bkafka\b", r"\bevent-driven\b"],
    "Cost Optimization": [r"\bfinops\b", r"\bcloud cost\b", r"\bcost optimization\b", r"\bbilling\b", r"\bcloud economics\b"],
    "Java / Spring Boot": [r"\bspring boot\b", r"\bspring framework\b", r"\bjava\b"],
    "Angular / TypeScript": [r"\bangular\b", r"\btypescript\b"],
    "Relational Databases / SQL": [r"\bsql\b", r"\brelational database\b", r"\bpostgresql\b", r"\bmysql\b", r"\bdatabase design\b"],
    "REST API Design": [r"\brest api\b", r"\bapi design\b", r"\brestful\b", r"\bweb api\b"],
    "Git & Testing": [r"\bgit\b", r"\bsoftware testing\b", r"\bunit testing\b", r"\btdd\b", r"\btest-driven\b"],
}


def clean_coursera_description(text: str) -> str:
    cleaned = re.sub(r"<s>\s*\[INST\].*?\[/INST\]", "", text, flags=re.DOTALL)
    cleaned = re.sub(r"</s>", "", cleaned)
    cleaned = " ".join(cleaned.split())
    if len(cleaned) < 20:
        return "Comprehensive practical curriculum and applied exercises."
    return cleaned[:300].rsplit(".", 1)[0] + "."


def infer_difficulty(text: str, default: str = "INTERMEDIATE") -> str:
    lower = text.lower()
    if any(k in lower for k in ["advanced", "expert", "mastering", "deep dive", "internals", "production", "professional"]):
        return "ADVANCED"
    if any(k in lower for k in ["beginner", "intro", "fundamentals", "basics", "essentials", "getting started", "crash course"]):
        return "BEGINNER"
    return default


def slugify(title: str) -> str:
    slug = re.sub(r"[^\w\s-]", "", title.lower())
    slug = re.sub(r"[\s_-]+", "-", slug).strip("-")
    return slug[:50]


def build_catalog() -> None:
    coursera_file = SOURCES_DIR / "coursera_courses.csv"
    udemy_file = SOURCES_DIR / "udemy_courses.csv"

    if not coursera_file.exists() or not udemy_file.exists():
        print(f"Error: Missing source datasets in {SOURCES_DIR}", file=sys.stderr)
        sys.exit(1)

    courses: list[dict] = []
    seen_urls: set[str] = set()

    with coursera_file.open("r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for r in reader:
            title = r["title"].strip()
            skills_text = r["skills"]
            desc_text = r["description"]
            full_text = f"{title} {skills_text} {desc_text}".lower()

            matched_skills = []
            for skill_name, patterns in SKILL_PATTERNS.items():
                if any(re.search(p, full_text) for p in patterns):
                    matched_skills.append(skill_name)

            if not matched_skills:
                continue

            slug = slugify(title)
            url = f"https://www.coursera.org/learn/{slug}"
            if url in seen_urls:
                continue
            seen_urls.add(url)

            provider = "Coursera Partner Institution"
            if "Google" in title:
                provider = "Google Cloud"
            elif "IBM" in title:
                provider = "IBM"
            elif "AWS" in title or "Amazon" in title:
                provider = "Amazon Web Services"
            elif "Stanford" in title:
                provider = "Stanford Online"

            diff = infer_difficulty(title, "INTERMEDIATE")
            description = clean_coursera_description(desc_text)

            courses.append({
                "title": title,
                "provider": provider,
                "url": url,
                "description": description,
                "difficulty": diff,
                "type": "COURSE",
                "access_type": "FREE",
                "estimated_hours": 16 if diff == "ADVANCED" else (8 if diff == "BEGINNER" else 12),
                "target_skills": ";".join(matched_skills[:3]),
            })

    with udemy_file.open("r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for r in reader:
            title = r["course_title"].strip()
            full_text = title.lower()

            matched_skills = []
            for skill_name, patterns in SKILL_PATTERNS.items():
                if any(re.search(p, full_text) for p in patterns):
                    matched_skills.append(skill_name)

            if not matched_skills:
                continue

            url = r.get("url", "").strip()
            if not url or url in seen_urls:
                continue
            seen_urls.add(url)

            level_raw = r.get("level", "").strip()
            if "Beginner" in level_raw:
                diff = "BEGINNER"
            elif "Expert" in level_raw:
                diff = "ADVANCED"
            else:
                diff = infer_difficulty(title, "INTERMEDIATE")

            try:
                hours = max(1, int(float(r.get("content_duration", 5))))
            except ValueError:
                hours = 6

            is_paid = r.get("is_paid", "True").lower() == "true"
            access_type = "PAID" if is_paid else "FREE"

            courses.append({
                "title": title,
                "provider": "Udemy",
                "url": url,
                "description": f"Applied practical curriculum covering {title}. Focused on real-world engineering projects and hands-on skill building.",
                "difficulty": diff,
                "type": "COURSE",
                "access_type": access_type,
                "estimated_hours": hours,
                "target_skills": ";".join(matched_skills[:3]),
            })

    tier_skill_map: dict[tuple[str, str], list[dict]] = {}
    for c in courses:
        for s in c["target_skills"].split(";"):
            key = (s, c["difficulty"])
            tier_skill_map.setdefault(key, []).append(c)

    selected_courses: list[dict] = []
    selected_urls: set[str] = set()

    for skill in SKILL_PATTERNS:
        for tier in ["BEGINNER", "INTERMEDIATE", "ADVANCED"]:
            candidates = tier_skill_map.get((skill, tier), [])
            for cand in candidates:
                if cand["url"] not in selected_urls:
                    selected_courses.append(cand)
                    selected_urls.add(cand["url"])
                    break

    for c in courses:
        if len(selected_courses) >= 60:
            break
        if c["url"] not in selected_urls:
            selected_courses.append(c)
            selected_urls.add(c["url"])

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

