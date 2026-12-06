import csv
import json
import os
import random
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

DATASETS_DIR = Path(__file__).resolve().parent.parent
ENRICHED_CATALOG_PATH = DATASETS_DIR / "enriched_catalog.csv"
TRAINING_DATA_PATH = DATASETS_DIR / "training_data.csv"
SCHEMA_PATH = DATASETS_DIR / "schemas" / "training_data.schema.json"
OLLAMA_SYSTEMONE_URL = os.getenv("OLLAMA_HOST_URL", "http://127.0.0.1:11434/v1/systemone")
MODEL_NAME = os.getenv("OLLAMA_MODEL", "tev1:0.8b")

DIFFICULTY_ORDINAL = {"BEGINNER": 1, "INTERMEDIATE": 2, "ADVANCED": 3}
BLOOM_ORDINAL = {
    "L1_REMEMBER": 1,
    "L2_UNDERSTAND": 2,
    "L3_APPLY": 3,
    "L4_ANALYZE": 4,
    "L5_EVALUATE": 5,
}

AUTHORITATIVE_SKILLS = [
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
]


def check_ollama() -> bool:
    if os.getenv("USE_OLLAMA", "true").lower() in ("false", "0", "no"):
        return False
    payload = json.dumps({
        "model": MODEL_NAME,
        "state": "test",
        "questions": {
            "q": {"type": "choice", "instructions": "test", "criteria": {"A": "a", "B": "b"}}
        },
    }).encode("utf-8")
    req = urllib.request.Request(OLLAMA_SYSTEMONE_URL, data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=2.0) as resp:
            return resp.status == 200
    except (urllib.error.URLError, TimeoutError, OSError):
        return False


def query_ollama_fit(state: str) -> float | None:
    payload = json.dumps({
        "model": MODEL_NAME,
        "state": state,
        "questions": {
            "fit_decision": {
                "instructions": "Does this course fit this learner gap effectively?",
                "type": "choice",
                "criteria": {
                    "FIT": "Matches learner current level and deficit without unmet prerequisites",
                    "NOT_FIT": "Too advanced, redundant, or prerequisites are missing",
                },
            }
        },
    }).encode("utf-8")
    req = urllib.request.Request(OLLAMA_SYSTEMONE_URL, data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=5.0) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            fit_ans = data.get("answers", {}).get("fit_decision", {})
            probs = fit_ans.get("probabilities", {})
            return round(float(probs.get("FIT", 0.5)), 4)
    except (urllib.error.URLError, TimeoutError, OSError, json.JSONDecodeError, KeyError):
        return None


def calculate_calibrated_fit(
    current_level: int,
    target_level: int,
    deficit: int,
    skill_match: bool,
    course_difficulty: str,
    course_bloom: str,
    prereq_met: bool,
) -> float:
    if not skill_match:
        return round(random.uniform(0.01, 0.15), 4)

    if deficit <= 0:
        return round(random.uniform(0.05, 0.20), 4)

    diff_val = DIFFICULTY_ORDINAL.get(course_difficulty, 2)
    bloom_val = BLOOM_ORDINAL.get(course_bloom, 2)

    expected_diff = 1 if current_level <= 2 else (2 if current_level <= 4 else 3)
    diff_distance = abs(diff_val - expected_diff)

    base_score = 0.90 - (diff_distance * 0.28)

    target_bloom = min(5, current_level + 1)
    bloom_distance = abs(bloom_val - target_bloom)
    base_score -= bloom_distance * 0.05

    if not prereq_met:
        base_score *= 0.35

    noise = random.gauss(0, 0.03)
    score = max(0.02, min(0.98, base_score + noise))
    return round(score, 4)


def generate_dataset() -> None:
    if not ENRICHED_CATALOG_PATH.exists():
        print(f"Error: Missing {ENRICHED_CATALOG_PATH}", file=sys.stderr)
        sys.exit(1)

    with ENRICHED_CATALOG_PATH.open("r", encoding="utf-8") as f:
        courses = list(csv.DictReader(f))

    random.seed(42)
    ollama_online = check_ollama()
    print(f"Ollama decision model status: {'ONLINE (' + MODEL_NAME + ')' if ollama_online else 'OFFLINE (Using calibrated formula)'}")

    num_learners = int(os.getenv("NUM_LEARNERS", "5000"))
    interactions: list[dict[str, Any]] = []

    courses_by_skill: dict[str, list[dict[str, Any]]] = {s: [] for s in AUTHORITATIVE_SKILLS}
    for c in courses:
        for s in c["target_skills"].split(";"):
            s_clean = s.strip()
            if s_clean in courses_by_skill:
                courses_by_skill[s_clean].append(c)

    anchor_cache: dict[str, float] = {}

    for learner_id in range(1, num_learners + 1):
        target_skill = random.choice(AUTHORITATIVE_SKILLS)
        current_level = random.randint(1, 4)
        target_level = random.randint(current_level + 1, 5)
        deficit = target_level - current_level

        learner_prereq_skills: set[str] = set()
        if random.random() > 0.3:
            learner_prereq_skills.update(random.sample(AUTHORITATIVE_SKILLS, k=random.randint(1, 3)))

        relevant_courses = courses_by_skill.get(target_skill, [])
        other_courses = [c for c in courses if c not in relevant_courses]

        candidate_sample: list[dict[str, Any]] = []
        if relevant_courses:
            candidate_sample.extend(random.sample(relevant_courses, k=min(4, len(relevant_courses))))
        if other_courses:
            candidate_sample.extend(random.sample(other_courses, k=2))

        for course in candidate_sample:
            course_skills = [s.strip() for s in course["target_skills"].split(";")]
            is_skill_match = target_skill in course_skills

            course_prereqs = [p.strip() for p in course["prerequisite_skills"].split(";") if p.strip() and p != "NONE"]
            prereq_met = 1 if (not course_prereqs or any(p in learner_prereq_skills for p in course_prereqs)) else 0

            cache_key = f"{current_level}_{target_level}_{course['id']}_{prereq_met}"

            if ollama_online and len(anchor_cache) < 20 and cache_key not in anchor_cache:
                state_desc = (
                    f"Learner has level {current_level} in {target_skill}, target is {target_level}, deficit {deficit}. "
                    f"Prerequisites {'MET' if prereq_met else 'UNMET'}. Course: {course['title']} "
                    f"(Difficulty: {course['difficulty']}, Bloom: {course['bloom_level']})."
                )
                model_fit = query_ollama_fit(state_desc)
                if model_fit is not None:
                    anchor_cache[cache_key] = model_fit

            if cache_key in anchor_cache:
                fit_score = anchor_cache[cache_key]
            else:
                fit_score = calculate_calibrated_fit(
                    current_level=current_level,
                    target_level=target_level,
                    deficit=deficit,
                    skill_match=is_skill_match,
                    course_difficulty=course["difficulty"],
                    course_bloom=course["bloom_level"],
                    prereq_met=bool(prereq_met),
                )

            fit_label = 1 if fit_score >= 0.65 else 0

            interactions.append({
                "learner_id": learner_id,
                "skill_name": target_skill,
                "current_level": current_level,
                "target_level": target_level,
                "deficit": deficit,
                "course_id": int(course["id"]),
                "course_difficulty": course["difficulty"],
                "course_bloom_level": course["bloom_level"],
                "prerequisite_met": prereq_met,
                "fit_score": fit_score,
                "fit_label": fit_label,
            })

    with TRAINING_DATA_PATH.open("w", newline="", encoding="utf-8") as f:
        fieldnames = [
            "learner_id",
            "skill_name",
            "current_level",
            "target_level",
            "deficit",
            "course_id",
            "course_difficulty",
            "course_bloom_level",
            "prerequisite_met",
            "fit_score",
            "fit_label",
        ]
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(interactions)

    print(f"Generated {len(interactions)} learner-course interaction pairs. Saved to {TRAINING_DATA_PATH}")


if __name__ == "__main__":
    generate_dataset()

