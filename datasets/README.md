# Datasets

Store source datasets and dataset documentation in this directory. Keep
generated or sensitive data out of version control unless explicitly required.

Schemas belong in [`schemas/`](schemas/).

## Current state

No training dataset is versioned yet. The recommendation engine currently in
`ml-service` is a content-based relevance model that is fitted at request time
on the resource catalog snapshot supplied by the backend, so it requires no
persisted dataset or pre-trained artifact.

## Consequences for supervised modelling

US-08 relies on a fitted relevance model; US-16 and US-17 will add experiment
tracking and automated model validation. A supervised gap-prediction or ranking
model requires a labelled dataset that does not exist yet:

- learner competency observations (`skillId`, `currentLevel`, `targetLevel`)
- the resource actually consumed and its outcome
- a stable split strategy and evaluation baseline

Until that dataset exists, no supervised accuracy metric can be reported and no
artifact can be registered. Document the schema here before training begins.
