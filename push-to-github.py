#!/usr/bin/env python3
"""Create the private repo devcoderama/mac-muse-dashboard (if needed) and
push the local tree as the first commit, using the classic PAT stored in
the custom.github-codespaces connection (repo scope).

Why not the github push-files CLI: the GitHub App behind it cannot create
repositories or write .github/workflows files. A classic PAT can do both.
This runs on the main VM only — free VMs never touch GitHub (Rams's rule).
"""
import base64
import json
import os
import sys
import urllib.request

sys.path.insert(0, "/opt/muse/skills/custom-connector-setup/bin")
from dynamic_credentials import add_surrogate_to_request, read_json_response

API = "https://api.github.com"
OWNER = "devcoderama"
REPO = "clipincome-public"
LOCAL = os.path.expanduser("~/workspace/clipincome-public")


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        raise RuntimeError("redirect refused, verify the endpoint")


def call(method, path, payload=None):
    url = API + path
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(url, method=method, data=data)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    if data is not None:
        req.add_header("Content-Type", "application/json")
    add_surrogate_to_request(req, "custom.github-codespaces", allowed_hosts=["api.github.com"])
    try:
        with urllib.request.build_opener(NoRedirect()).open(req, timeout=60) as resp:
            return resp.status, read_json_response(resp)
    except urllib.error.HTTPError as e:
        body = e.read().decode(errors="replace")
        return e.code, json.loads(body) if body else {}


# GitHub classic PAT needs the separate `workflow` scope to push files
# under .github/workflows/. Until the token has it, SKIP_WORKFLOW=1
# leaves the workflow file out of the push.
def collect_files():
    skip_workflow = os.environ.get("SKIP_WORKFLOW") == "1"
    out = []
    for root, dirs, files in os.walk(LOCAL):
        dirs[:] = sorted(d for d in dirs if d not in (".git", "__pycache__", "build", ".gradle", ".kotlin"))
        for name in sorted(files):
            full = os.path.join(root, name)
            rel = os.path.relpath(full, LOCAL).replace(os.sep, "/")
            if skip_workflow and rel.startswith(".github/workflows/"):
                print("skipping (no workflow scope yet):", rel)
                continue
            if name == ".env" or name.endswith((".jks", ".keystore", ".pass", ".apk")) or name == "local.properties":
                print("skipping (local secret file, stays on VM only):", rel)
                continue
            if name == "current_task.txt":
                print("skipping (per-agent runtime file, stays on VM only):", rel)
                continue
            if name.startswith("tasks-inbox"):
                print("skipping (per-agent runtime file, stays on VM only):", rel)
                continue
            with open(full, "rb") as f:
                out.append((rel, f.read()))
    return out


def main():
    status, repo = call("POST", "/user/repos", {
        "name": REPO, "private": False,
        "description": "ClipIncome publik 3 user: Android + API Vercel + Supabase",
    })
    if status == 201:
        print("repo created:", repo["html_url"])
    elif status == 422:
        print("repo already exists, pushing to it")
    else:
        print(f"repo create failed: HTTP {status}: {json.dumps(repo)[:500]}")
        return 1

    files = collect_files()
    print(f"{len(files)} files to push")
    # Seed the first commit if the repo is empty: the git data API refuses
    # blobs in an empty repo (409 "Git Repository is empty").
    status, ref_main = call("GET", f"/repos/{OWNER}/{REPO}/git/refs/heads/main")
    parents = []
    if status == 200:
        parents = [ref_main["object"]["sha"]]
        print("base commit:", parents[0])
    else:
        seed_rel, seed_data = files[0]
        status, seed = call("PUT", f"/repos/{OWNER}/{REPO}/contents/{seed_rel}",
                            {"message": "Initial commit: seed",
                             "content": base64.b64encode(seed_data).decode()})
        if status not in (201, 200):
            print(f"seed failed: HTTP {status}: {json.dumps(seed)[:300]}")
            return 1
        parents = [seed["commit"]["sha"]]
        print("seeded first commit with", seed_rel)
    tree = []
    for rel, data in files:
        status, blob = call("POST", f"/repos/{OWNER}/{REPO}/git/blobs",
                            {"content": base64.b64encode(data).decode(), "encoding": "base64"})
        if status != 201:
            print(f"blob failed for {rel}: HTTP {status}: {json.dumps(blob)[:300]}")
            return 1
        tree.append({"path": rel, "mode": "100644", "type": "blob", "sha": blob["sha"]})
    status, tree_resp = call("POST", f"/repos/{OWNER}/{REPO}/git/trees",
                             {"tree": tree})
    if status != 201:
        print(f"tree failed: HTTP {status}: {json.dumps(tree_resp)[:300]}")
        return 1
    status, commit = call("POST", f"/repos/{OWNER}/{REPO}/git/commits",
                          {"message": "ClipIncome publik: Android UI sama ClipIncome pribadi + API Vercel + Supabase pub_*",
                           "tree": tree_resp["sha"], "parents": parents})
    if status != 201:
        print(f"commit failed: HTTP {status}: {json.dumps(commit)[:300]}")
        return 1
    # main exists now (seed or previous run): fast-forward it.
    status, ref = call("PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/main",
                       {"sha": commit["sha"], "force": False})
    if status != 200:
        print(f"ref update failed: HTTP {status}: {json.dumps(ref)[:300]}")
        return 1
    print("pushed:", commit["html_url"])
    print("repo:", f"https://github.com/{OWNER}/{REPO}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
