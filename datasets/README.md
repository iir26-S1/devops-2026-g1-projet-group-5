# Datasets

This directory houses the foundational course catalogs, schema definitions, validation scripts, and generated datasets used by the SkillGap recommendation pipeline.

## 1. Directory Structure

```text
datasets/
├── README.md
├── raw_courses.csv                     # Standardized raw course catalog (42 curated courses)
├── schemas/
│   └── course_catalog.schema.json      # JSON Schema for resource catalog validation
└── scripts/
    └── validate_catalog.py             # Validation CLI verifying skill and tier coverage
```

## 2. Raw Course Catalog (`raw_courses.csv`)

The seed catalog provides baseline course coverage across all 14 competencies defined in the authoritative framework (`io.skillgap.backend.framework.service.FrameworkInitializer`):

- **DevOps Engineer:** Docker, Kubernetes, CI/CD Pipelines, Linux Administration, Terraform.
- **Cloud Architect:** Cloud Infrastructure, Networking & Security, Microservices Architecture, Cost Optimization, Kubernetes.
- **Full-Stack Developer:** Java / Spring Boot, Angular / TypeScript, Relational Databases / SQL, REST API Design, Git & Testing.

Every competency includes verified resources across all three difficulty tiers (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`).

### Column Specifications

| Column | Type | Constraints / Allowed Values | Description |
| :--- | :--- | :--- | :--- |
| `id` | Integer | Positive, unique | Unique identifier for catalog reference |
| `title` | String | Non-empty | Official course or documentation title |
| `provider` | String | Non-empty | Publishing institution or vendor (e.g. CNCF, Red Hat, AWS) |
| `url` | URI | HTTPS scheme, valid host | Canonical link to course material |
| `description` | String | Non-empty | Course syllabus and learning objectives |
| `difficulty` | Enum | `BEGINNER`, `INTERMEDIATE`, `ADVANCED` | Targeted mastery level |
| `type` | Enum | `COURSE`, `DOCUMENTATION`, `VIDEO`, `WORKSHOP` | Delivery format |
| `access_type` | Enum | `FREE`, `SUBSCRIPTION`, `PAID` | Access licensing model |
| `estimated_hours` | Integer | $\ge 1$ | Required study duration in hours |
| `target_skills` | String | Semicolon-separated | Competency names matching framework entities |

## 3. Catalog Validation

Run the catalog validator to ensure schema integrity and full tier coverage:

```bash
python3 datasets/scripts/validate_catalog.py
```

The script asserts that:
1. No duplicate IDs or URLs exist.
2. Every linked skill belongs to the authoritative framework.
3. Every competency has coverage across all 3 difficulty tiers.
4. All URLs follow standard HTTPS schemes.

## 4. Pipeline Stages

1. **Step 1 (Raw Catalog):** Curated `raw_courses.csv` establishing verified course metadata.
2. **Step 2 (Offline Enrichment):** Batch script querying an Ollama decision model to extract prerequisite concepts and cognitive Bloom levels.
3. **Step 3 (Synthetic Interaction Generator):** Generates calibrated learner-course pairs with predicted pedagogical fit scores.
4. **Step 4 (Model Training):** Trains a lightweight classifier (`model.joblib`) for serving in `ml-service`.
