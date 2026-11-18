import csv
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

DATASETS_DIR = Path(__file__).resolve().parent.parent
RAW_CATALOG_PATH = DATASETS_DIR / "raw_courses.csv"
ENRICHED_CATALOG_PATH = DATASETS_DIR / "enriched_catalog.csv"
OLLAMA_SYSTEMONE_URL = os.getenv("OLLAMA_HOST_URL", "http://127.0.0.1:11434/v1/systemone")
MODEL_NAME = os.getenv("OLLAMA_MODEL", "tev1:0.8b")

PREREQUISITE_DEPENDENCIES = {
    "Kubernetes": ["Docker", "Linux Administration"],
    "CI/CD Pipelines": ["Git & Testing", "Linux Administration"],
    "Terraform": ["Cloud Infrastructure", "Linux Administration"],
    "Microservices Architecture": ["Java / Spring Boot", "REST API Design"],
    "Angular / TypeScript": ["REST API Design"],
    "Docker": ["Linux Administration"],
    "Cost Optimization": ["Cloud Infrastructure"],
}

BLOOM_CRITERIA = {
    "L1_REMEMBER": "Recall basic syntax, terminal commands, tool names, and definitions",
    "L2_UNDERSTAND": "Explain architectural concepts, core principles, and fundamentals",
    "L3_APPLY": "Execute code, build containers, implement APIs, deploy pipelines",
    "L4_ANALYZE": "Troubleshoot distributed failures, examine internals, analyze security",
    "L5_EVALUATE": "Architect enterprise infrastructure, design cost models, optimize production",
}

PREREQ_CRITERIA = {
    "NONE": "Suitable for beginners with no prior specialized engineering background",
    "FOUNDATIONAL": "Requires understanding of software development or command line basics",
    "ADVANCED": "Requires solid production experience in distributed backend or cloud systems",
}


def check_ollama_availability() -> bool:
    if os.getenv("USE_OLLAMA", "true").lower() in ("false", "0", "no"):
        return False
    payload = json.dumps({"model": MODEL_NAME, "state": "test", "questions": {"q": {"type": "choice", "instructions": "test", "criteria": {"A": "a", "B": "b"}}}}).encode("utf-8")
    req = urllib.request.Request(OLLAMA_SYSTEMONE_URL, data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=3.0) as resp:
            return resp.status == 200
    except (urllib.error.URLError, TimeoutError, ConnectionResetError, OSError):
        return False


def query_ollama_systemone(title: str, description: str, difficulty: str) -> dict[str, Any] | None:
    state_text = f"Title: {title}. Syllabus: {description}. Catalog Difficulty: {difficulty}."
    payload = json.dumps({
        "model": MODEL_NAME,
        "state": state_text,
        "questions": {
            "bloom_level": {
                "instructions": "Determine the Bloom cognitive taxonomy level for this curriculum.",
                "type": "choice",
                "criteria": BLOOM_CRITERIA,
            },
            "prerequisite_level": {
                "instructions": "Determine the required entry prerequisite level for this course.",
                "type": "choice",
                "criteria": PREREQ_CRITERIA,
            },
        },
    }).encode("utf-8")

    req = urllib.request.Request(OLLAMA_SYSTEMONE_URL, data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=10.0) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            answers = data.get("answers", {})
            bloom_ans = answers.get("bloom_level", {})
            prereq_ans = answers.get("prerequisite_level", {})
            return {
                "bloom_level": bloom_ans.get("choice", "L3_APPLY"),
                "bloom_confidence": round(float(bloom_ans.get("confidence", 0.75)), 4),
                "prerequisite_level": prereq_ans.get("choice", "FOUNDATIONAL"),
            }
    except (urllib.error.URLError, TimeoutError, OSError, json.JSONDecodeError, KeyError):
        return None


def fallback_bloom_level(title: str, description: str, difficulty: str) -> tuple[str, float, str]:
    text = f"{title} {description}".lower()

    if difficulty == "ADVANCED" or any(w in text for w in ["architect", "production", "internals", "troubleshoot", "deep dive"]):
        bloom = "L5_EVALUATE" if any(w in text for w in ["architect", "enterprise", "finops", "governance"]) else "L4_ANALYZE"
        prereq = "ADVANCED"
        conf = 0.82
    elif difficulty == "INTERMEDIATE" or any(w in text for w in ["build", "develop", "hands-on", "create", "implement", "deploy"]):
        bloom = "L3_APPLY"
        prereq = "FOUNDATIONAL"
        conf = 0.85
    else:
        bloom = "L1_REMEMBER" if any(w in text for w in ["intro", "basics", "fundamentals", "what is"]) else "L2_UNDERSTAND"
        prereq = "NONE"
        conf = 0.88

    return bloom, conf, prereq


def derive_prerequisite_skills(target_skills_str: str, prereq_level: str) -> str:
    if prereq_level == "NONE":
        return "NONE"

    skills = [s.strip() for s in target_skills_str.split(";") if s.strip()]
    prereqs: list[str] = []

    for s in skills:
        if s in PREREQUISITE_DEPENDENCIES:
            for dep in PREREQUISITE_DEPENDENCIES[s]:
                if dep not in prereqs and dep not in skills:
                    prereqs.append(dep)

    if not prereqs:
        return "NONE" if prereq_level == "FOUNDATIONAL" else "Git & Testing"

    return ";".join(prereqs[:2])


def enrich_catalog() -> None:
    if not RAW_CATALOG_PATH.exists():
        print(f"Error: {RAW_CATALOG_PATH} does not exist", file=sys.stderr)
        sys.exit(1)

    ollama_ready = check_ollama_availability()
    print(f"Ollama decision model status: {'ONLINE (' + MODEL_NAME + ')' if ollama_ready else 'OFFLINE (Using deterministic fallback)'}")

    with RAW_CATALOG_PATH.open("r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        courses = list(reader)

    enriched_rows: list[dict[str, Any]] = []
    ollama_hits = 0
    fallback_hits = 0
    start_time = time.time()

    for idx, row in enumerate(courses, start=1):
        title = row["title"]
        desc = row["description"]
        diff = row["difficulty"]
        target_skills = row["target_skills"]

        decision = query_ollama_systemone(title, desc, diff) if ollama_ready else None

        if decision is not None:
            bloom_level = decision["bloom_level"]
            bloom_conf = decision["bloom_confidence"]
            prereq_level = decision["prerequisite_level"]
            ollama_hits += 1
        else:
            bloom_level, bloom_conf, prereq_level = fallback_bloom_level(title, desc, diff)
            fallback_hits += 1

        prereq_skills = derive_prerequisite_skills(target_skills, prereq_level)

        enriched_rows.append({
            "id": row["id"],
            "title": title,
            "provider": row["provider"],
            "url": row["url"],
            "description": desc,
            "difficulty": diff,
            "type": row["type"],
            "access_type": row["access_type"],
            "estimated_hours": row["estimated_hours"],
            "target_skills": target_skills,
            "bloom_level": bloom_level,
            "prerequisite_level": prereq_level,
            "prerequisite_skills": prereq_skills,
            "bloom_confidence": bloom_conf,
        })

        if idx % 10 == 0 or idx == len(courses):
            print(f"Processed {idx}/{len(courses)} courses (Ollama: {ollama_hits}, Fallback: {fallback_hits})")

    with ENRICHED_CATALOG_PATH.open("w", newline="", encoding="utf-8") as f:
        fieldnames = [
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
            "bloom_level",
            "prerequisite_level",
            "prerequisite_skills",
            "bloom_confidence",
        ]
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(enriched_rows)

    elapsed = round(time.time() - start_time, 2)
    print(f"Catalog enrichment completed in {elapsed}s. Saved to {ENRICHED_CATALOG_PATH}")


if __name__ == "__main__":
    enrich_catalog()

