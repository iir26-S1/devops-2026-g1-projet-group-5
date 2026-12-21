import json
import os
import re
import sys
from urllib.parse import quote
from urllib.request import Request, urlopen


def deletion_candidates(versions, keep):
    published = []
    latest_count = 0
    for version in versions:
        tags = version["metadata"]["container"]["tags"]
        if "latest" in tags:
            latest_count += 1
        if any(re.fullmatch(r"[0-9a-f]{40}", tag) for tag in tags):
            published.append(version)
    if latest_count != 1:
        raise ValueError("Expected exactly one version tagged latest")
    published.sort(key=lambda version: (version["created_at"], version["id"]), reverse=True)
    return [
        version for version in published[keep:]
        if "latest" not in version["metadata"]["container"]["tags"]
        and all(re.fullmatch(r"[0-9a-f]{40}", tag) for tag in version["metadata"]["container"]["tags"])
    ]


def request(url, token, method="GET"):
    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {token}",
        "X-GitHub-Api-Version": "2022-11-28",
    }
    with urlopen(Request(url, headers=headers, method=method)) as response:
        return json.load(response) if method == "GET" else None


def main():
    owner = quote(os.environ["GITHUB_REPOSITORY_OWNER"], safe="")
    token = os.environ["GH_TOKEN"]
    keep = int(os.environ["IMAGE_VERSIONS_TO_KEEP"])
    if keep < 1:
        raise ValueError("IMAGE_VERSIONS_TO_KEEP must be positive")
    base = f"{os.environ['GITHUB_API_URL']}/orgs/{owner}/packages/container"
    for name in ("skillgap-frontend", "skillgap-backend", "skillgap-ml-service"):
        endpoint = f"{base}/{name}/versions"
        versions = []
        page = 1
        while True:
            batch = request(f"{endpoint}?per_page=100&page={page}", token)
            versions.extend(batch)
            if len(batch) < 100:
                break
            page += 1
        for version in deletion_candidates(versions, keep):
            request(f"{endpoint}/{version['id']}", token, "DELETE")
            print(f"Deleted {name} version {version['id']}", flush=True)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Image retention failed: {error}", file=sys.stderr)
        sys.exit(1)
