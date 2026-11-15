from __future__ import annotations

import hashlib
import json
from dataclasses import dataclass

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from skillgap_ml.gap_analysis import DIFFICULTY_RANK, Gap, severity_weight

MODEL_VERSION = "content-tfidf-1.1.0"


@dataclass(frozen=True)
class CandidateSkill:
    skill_id: int
    name: str


@dataclass(frozen=True)
class ResourceCandidate:
    resource_id: int
    title: str
    provider: str
    url: str
    description: str | None
    resource_type: str
    difficulty: str
    language: str
    access_type: str
    estimated_hours: int
    skills: tuple[CandidateSkill, ...]

    def document(self) -> str:
        parts = [self.title, self.provider, self.resource_type, self.difficulty]
        if self.description:
            parts.append(self.description)
        parts.extend(skill.name for skill in self.skills)
        return " ".join(parts)

    def mapped_skill_ids(self) -> frozenset[int]:
        return frozenset(skill.skill_id for skill in self.skills)


@dataclass(frozen=True)
class RankedModule:
    resource: ResourceCandidate
    target_skill_id: int
    target_skill_name: str | None
    severity: str
    relevance_score: float
    confidence_score: float
    justification: str


class RelevanceModel:
    """Content-based relevance model fitted on the catalog snapshot of a request.

    The vectorizer learns vocabulary and inverse document frequencies from the
    supplied resources, so ranking comes from a fitted model rather than from
    hand-written keyword rules. An explicit catalog skill mapping short-circuits
    the similarity stage because that mapping is authoritative.
    """

    def __init__(self, candidates: list[ResourceCandidate]) -> None:
        if not candidates:
            raise ValueError("At least one resource candidate is required to fit the model")
        self._candidates = candidates
        self._vectorizer = TfidfVectorizer(
            lowercase=True,
            sublinear_tf=True,
            ngram_range=(1, 2),
            min_df=1,
        )
        self._matrix = self._vectorizer.fit_transform(
            [candidate.document() for candidate in candidates]
        )
        self._fingerprint = self._compute_fingerprint()

    @property
    def version(self) -> str:
        return MODEL_VERSION

    @property
    def fingerprint(self) -> str:
        return self._fingerprint

    @property
    def vocabulary_size(self) -> int:
        return len(self._vectorizer.vocabulary_)

    def _compute_fingerprint(self) -> str:
        vocabulary = sorted(self._vectorizer.vocabulary_.items())
        idf = [round(float(value), 6) for value in self._vectorizer.idf_]
        payload = json.dumps(
            {
                "modelVersion": MODEL_VERSION,
                "vocabulary": [[token, index] for token, index in vocabulary],
                "idf": idf,
            },
            sort_keys=True,
            separators=(",", ":"),
        )
        return hashlib.sha256(payload.encode("utf-8")).hexdigest()

    def similarity_to_skill(self, skill_name: str) -> list[float]:
        query = self._vectorizer.transform([skill_name])
        similarities = cosine_similarity(query, self._matrix)[0]
        return [float(value) for value in similarities]

    def rank(self, gaps: list[Gap], max_recommendations: int) -> list[RankedModule]:
        best_by_resource: dict[int, RankedModule] = {}

        for gap in gaps:
            similarities = (
                self.similarity_to_skill(gap.skill_name)
                if gap.skill_name
                else [0.0] * len(self._candidates)
            )

            for index, candidate in enumerate(self._candidates):
                explicitly_mapped = gap.skill_id in candidate.mapped_skill_ids()
                relevance = 1.0 if explicitly_mapped else round(similarities[index], 4)
                if relevance <= 0.0:
                    continue

                module = RankedModule(
                    resource=candidate,
                    target_skill_id=gap.skill_id,
                    target_skill_name=gap.skill_name,
                    severity=gap.severity,
                    relevance_score=relevance,
                    confidence_score=round(min(relevance * severity_weight(gap.gap_score), 1.0), 4),
                    justification=self._justification(gap, candidate, relevance, explicitly_mapped),
                )

                current = best_by_resource.get(candidate.resource_id)
                if current is None or self._sort_key(module) < self._sort_key(current):
                    best_by_resource[candidate.resource_id] = module

        ranked = sorted(best_by_resource.values(), key=self._sort_key)
        return ranked[:max_recommendations]

    @staticmethod
    def _justification(
        gap: Gap,
        candidate: ResourceCandidate,
        relevance: float,
        explicitly_mapped: bool,
    ) -> str:
        skill_label = gap.skill_name or f"skill {gap.skill_id}"
        deficit_text = (
            f"observed L{gap.current_level} against required L{gap.target_level} "
            f"({gap.deficit} level deficit, {gap.severity})"
        )
        if explicitly_mapped:
            coverage = f"catalog maps this resource to {skill_label}"
        else:
            coverage = (
                f"content similarity {relevance:.2f} with {skill_label} "
                f"at {candidate.difficulty} difficulty"
            )
        return f"Targets {skill_label}: {deficit_text}; {coverage}."

    @staticmethod
    def _sort_key(module: RankedModule) -> tuple[float, int, int]:
        return (
            -module.confidence_score,
            DIFFICULTY_RANK.get(module.resource.difficulty, 0),
            module.resource.resource_id,
        )