import { Buffer } from "node:buffer"
import { timingSafeEqual } from "node:crypto"

const FILE_PATH = "data/countdown-backup.enc.json"
const API_VERSION = "2022-11-28"

function json(data, status = 200) {
  return Response.json(data, { status })
}

function authorized(request, expectedSecret) {
  const header = request.headers.get("authorization") ?? ""
  if (!header.startsWith("Bearer ")) return false
  const supplied = Buffer.from(header.slice(7), "utf8")
  const expected = Buffer.from(expectedSecret, "utf8")
  return supplied.length === expected.length && timingSafeEqual(supplied, expected)
}

function githubConfig() {
  const token = Netlify.env.get("GITHUB_TOKEN")
  const owner = Netlify.env.get("GITHUB_OWNER")
  const repo = Netlify.env.get("GITHUB_REPO")
  const branch = Netlify.env.get("GITHUB_BRANCH") || "countdown-backups"
  if (!token || !owner || !repo) {
    throw new Error("Netlify is missing GITHUB_TOKEN, GITHUB_OWNER, or GITHUB_REPO")
  }
  return { token, owner, repo, branch }
}

function githubHeaders(token) {
  return {
    Accept: "application/vnd.github+json",
    Authorization: `Bearer ${token}`,
    "X-GitHub-Api-Version": API_VERSION,
    "User-Agent": "FestivalCountdown-Netlify-Sync",
    "Content-Type": "application/json",
  }
}


async function ensureBackupBranch(config) {
  const base = `https://api.github.com/repos/${encodeURIComponent(config.owner)}/${encodeURIComponent(config.repo)}`
  const headers = githubHeaders(config.token)
  const branchRef = `${base}/git/ref/heads/${encodeURIComponent(config.branch)}`
  const existing = await fetch(branchRef, { headers })
  if (existing.ok) return
  if (existing.status !== 404) throw new Error(`GitHub branch lookup failed (${existing.status})`)

  // Keep backups off main so each sync does not trigger an app build or Netlify redeploy.
  const source = await fetch(`${base}/git/ref/heads/main`, { headers })
  if (!source.ok) throw new Error(`GitHub base branch lookup failed (${source.status})`)
  const sourceJson = await source.json()
  const created = await fetch(`${base}/git/refs`, {
    method: "POST",
    headers,
    body: JSON.stringify({ ref: `refs/heads/${config.branch}`, sha: sourceJson.object.sha }),
  })
  if (!created.ok && created.status !== 422) {
    throw new Error(`GitHub backup branch creation failed (${created.status})`)
  }
}

function githubFileUrl(owner, repo, branch) {
  const ownerPart = encodeURIComponent(owner)
  const repoPart = encodeURIComponent(repo)
  return `https://api.github.com/repos/${ownerPart}/${repoPart}/contents/${FILE_PATH}?ref=${encodeURIComponent(branch)}`
}

async function readGithubFile(config) {
  const response = await fetch(githubFileUrl(config.owner, config.repo, config.branch), {
    headers: githubHeaders(config.token),
  })
  if (response.status === 404) return null
  if (!response.ok) throw new Error(`GitHub read failed (${response.status})`)
  return response.json()
}

function validateEnvelope(payload) {
  const backup = payload?.backup
  if (payload?.schemaVersion !== 1 || !backup || backup.schemaVersion !== 1 ||
      backup.algorithm !== "AES-256-GCM" || backup.kdf !== "PBKDF2WithHmacSHA256" ||
      typeof backup.salt !== "string" || typeof backup.iv !== "string" ||
      typeof backup.ciphertext !== "string") {
    return false
  }
  // No plain-text personal data is accepted by this endpoint.
  return backup.ciphertext.length > 0 && backup.ciphertext.length < 5_000_000
}

export default async (request) => {
  if (request.method !== "GET" && request.method !== "POST") {
    return json({ error: "Method not allowed" }, 405)
  }

  const syncSecret = Netlify.env.get("SYNC_SECRET")
  if (!syncSecret || syncSecret.length < 16) {
    return json({ error: "Netlify SYNC_SECRET is not configured correctly" }, 503)
  }
  if (!authorized(request, syncSecret)) {
    return json({ error: "Unauthorized" }, 401)
  }

  let config
  try {
    config = githubConfig()
  } catch (error) {
    return json({ error: error.message }, 503)
  }

  try {
    await ensureBackupBranch(config)
    if (request.method === "GET") {
      const file = await readGithubFile(config)
      if (!file) return json({ error: "No cloud backup exists yet" }, 404)
      const encoded = String(file.content ?? "").replace(/\s/g, "")
      const payload = JSON.parse(Buffer.from(encoded, "base64").toString("utf8"))
      if (!validateEnvelope(payload)) return json({ error: "Cloud backup format is invalid" }, 422)
      return json({ ok: true, backup: payload.backup, updatedAt: payload.updatedAt ?? null })
    }

    const raw = await request.text()
    if (raw.length > 5_500_000) return json({ error: "Backup is too large" }, 413)
    const payload = JSON.parse(raw)
    if (!validateEnvelope(payload)) return json({ error: "Encrypted backup payload is invalid" }, 400)

    const existing = await readGithubFile(config)
    const document = {
      schemaVersion: 1,
      updatedAt: Number(payload.updatedAt) || Date.now(),
      backup: payload.backup,
    }
    const content = Buffer.from(JSON.stringify(document), "utf8").toString("base64")
    const body = {
      message: "chore(sync): update encrypted countdown backup",
      content,
      branch: config.branch,
    }
    if (existing?.sha) body.sha = existing.sha

    const saveResponse = await fetch(
      `https://api.github.com/repos/${encodeURIComponent(config.owner)}/${encodeURIComponent(config.repo)}/contents/${FILE_PATH}`,
      {
        method: "PUT",
        headers: githubHeaders(config.token),
        body: JSON.stringify(body),
      },
    )
    if (!saveResponse.ok) {
      const detail = await saveResponse.json().catch(() => ({}))
      console.error("GitHub backup write failed", saveResponse.status, detail?.message)
      return json({ error: `GitHub write failed (${saveResponse.status})` }, 502)
    }
    const saved = await saveResponse.json()
    return json({
      ok: true,
      message: "加密备份已保存到 GitHub",
      commit: saved.commit?.sha ?? null,
      updatedAt: document.updatedAt,
    })
  } catch (error) {
    console.error("Countdown cloud sync failed", error)
    return json({ error: error instanceof Error ? error.message : "Cloud sync failed" }, 502)
  }
}
