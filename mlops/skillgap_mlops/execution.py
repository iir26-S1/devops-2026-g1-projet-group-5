from __future__ import annotations

from collections.abc import Mapping, Sequence
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Protocol


@dataclass(frozen=True)
class TrainingExecution:
    """Output of a training function: the fitted model and its held-out evaluation metrics."""

    model: Any
    metrics: Mapping[str, float]
    input_example: Any | None = None
    extra_artifacts: Sequence[Path] = field(default_factory=tuple)


class TrainingExecutor(Protocol):
    """Callable contract implemented by any trainable pipeline (reference or business)."""

    def __call__(
        self,
        dataset_path: Path,
        hyperparameters: Mapping[str, Any],
        random_seed: int,
    ) -> TrainingExecution: ...
