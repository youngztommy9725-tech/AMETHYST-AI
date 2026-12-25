package ai.antigem.data.skills

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Automatically downloads and installs the CodeGraph skill as a default skill
 * across all 5 OSMIUM AI Coding Agents (Antigravity, Claude Code, Codex, OpenCode, DeepSeek)
 * plus a zero-dependency Python AST code graph builder in ~/.local/bin/osmi-codegraph.py.
 */
object CodeGraphInstaller {
    private const val TAG = "CodeGraphInstaller"
    private const val PREFS = "osmium_codegraph_prefs"
    private const val KEY_INSTALLED_VER = "installed_version"
    private const val CURRENT_VER = 1

    private val UPSTREAM_URLS = listOf(
        "https://raw.githubusercontent.com/youngztommy9725-tech/AMETHYST-AI/main/skills/codegraph/SKILL.md",
        "https://raw.githubusercontent.com/tirth8205/code-review-graph/main/skills/code-review-graph/SKILL.md"
    )

    private val TARGET_REL_PATHS = listOf(
        ".gemini/config/skills/codegraph/SKILL.md",
        ".gemini/antigravity/skills/codegraph/SKILL.md",
        ".claude/skills/codegraph/SKILL.md",
        ".codex/skills/codegraph/SKILL.md",
        ".config/opencode/skills/codegraph/SKILL.md",
        ".dsh/skills/codegraph/SKILL.md"
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow("Chưa kiểm tra")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun ensureInstalledAsync(context: Context, forceDownload: Boolean = false) {
        val appCtx = context.applicationContext
        if (_busy.value) return
        scope.launch {
            installNow(appCtx, forceDownload)
        }
    }

    private fun installNow(context: Context, forceDownload: Boolean) {
        _busy.value = true
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val homeDir = File(context.filesDir, "home").apply { mkdirs() }
            val allPresent = TARGET_REL_PATHS.all { File(homeDir, it).let { f -> f.exists() && f.length() > 100 } }
            val helperFile = File(homeDir, ".local/bin/osmi-codegraph.py")

            if (!forceDownload && allPresent && helperFile.exists() && prefs.getInt(KEY_INSTALLED_VER, 0) >= CURRENT_VER) {
                _status.value = "Sẵn sàng (5/5 Agent)"
                return
            }

            _status.value = "Đang tải CodeGraph..."
            val downloaded = fetchUpstreamSkill()
            val skillContent = downloaded ?: DEFAULT_SKILL_MD
            val sourceLabel = if (downloaded != null) "Online" else "Built-in"

            var written = 0
            for (rel in TARGET_REL_PATHS) {
                val target = File(homeDir, rel)
                target.parentFile?.mkdirs()
                target.writeText(skillContent, Charsets.UTF_8)
                written++
            }

            helperFile.parentFile?.mkdirs()
            helperFile.writeText(CODEGRAPH_PY, Charsets.UTF_8)
            helperFile.setExecutable(true, false)

            prefs.edit().putInt(KEY_INSTALLED_VER, CURRENT_VER).apply()
            _status.value = "Đã cài ($written đường dẫn · $sourceLabel)"
            Log.i(TAG, "CodeGraph default skill installed ($written paths, source=$sourceLabel)")
        } catch (t: Throwable) {
            Log.w(TAG, "CodeGraph auto-install failed", t)
            _status.value = "Lỗi cài: ${t.message ?: "IO"}"
        } finally {
            _busy.value = false
        }
    }

    private fun fetchUpstreamSkill(): String? {
        for (urlStr in UPSTREAM_URLS) {
            try {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "OSMIUM-CodeGraph/1.0")
                }
                if (conn.responseCode == 200) {
                    val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    conn.disconnect()
                    if (text.length > 120 && text.contains("name:")) {
                        return text
                    }
                } else {
                    conn.disconnect()
                }
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private val DEFAULT_SKILL_MD = """
---
name: codegraph
description: "Default OSMIUM CodeGraph skill. Use for codebase architecture questions, dependency mapping, symbol lookup, call graphs, and impact analysis before doing brute-force file reads."
---

# CodeGraph (OSMIUM Default Skill)

Build and query a fast, persistent codebase knowledge graph (`codegraph-out/graph.json` & `codegraph-out/REPORT.md`) before reading dozens of raw files.

## Quick Commands

1. **Build / Update CodeGraph for current workspace**:
```bash
python3 ~/.local/bin/osmi-codegraph.py build .
```

2. **Query symbols, callers, imports, or architecture**:
```bash
python3 ~/.local/bin/osmi-codegraph.py query "<symbol_or_keyword>"
python3 ~/.local/bin/osmi-codegraph.py summary
```

## Workflow Rules
- If `codegraph-out/graph.json` already exists in the project root, query it first instead of scanning every file blindly.
- When refactoring or fixing bugs across multiple files, run `build .` then `query <symbol>` to find all files importing or referencing that symbol.
- Works 100% offline on Android Termux with zero pip dependencies (supports `.kt`, `.java`, `.py`, `.js`, `.ts`, `.tsx`, `.go`, `.lua`, `.rs`).
""".trimIndent() + "\n"

    private val CODEGRAPH_PY = """
#!/usr/bin/env python3
import json, os, re, sys
from collections import Counter

EXTS = {'.kt', '.java', '.py', '.js', '.ts', '.tsx', '.jsx', '.go', '.lua', '.rs', '.c', '.cpp', '.h'}
SKIP = {'.git', 'node_modules', 'build', '.gradle', 'dist', '__pycache__', '.next', 'codegraph-out', 'graphify-out'}
DEF_RE = re.compile(r'^\s*(?:export\s+)?(?:public\s+|private\s+|internal\s+|suspend\s+|async\s+|local\s+)*(?:class|object|interface|fun|def|function|struct|enum)\s+([A-Za-z_][A-Za-z0-9_]*)')
IMP_RE = re.compile(r'^\s*(?:import|from|require\(|include)\s+["\']?([A-Za-z0-9_./:-]+)')

def build(root='.'):
    root = os.path.abspath(root)
    nodes = {}
    for dp, dns, fns in os.walk(root):
        dns[:] = [d for d in dns if d not in SKIP and not d.startswith('.')]
        for fn in fns:
            ext = os.path.splitext(fn)[1].lower()
            if ext not in EXTS:
                continue
            full = os.path.join(dp, fn)
            rel = os.path.relpath(full, root)
            try:
                lines = open(full, 'r', encoding='utf-8', errors='ignore').read().splitlines()
            except Exception:
                continue
            defs, imps = [], []
            for idx, ln in enumerate(lines, 1):
                m = DEF_RE.match(ln)
                if m:
                    defs.append({'name': m.group(1), 'line': idx})
                im = IMP_RE.match(ln)
                if im:
                    imps.append(im.group(1))
            nodes[rel] = {'lines': len(lines), 'defs': defs[:80], 'imports': imps[:40]}

    out_dir = os.path.join(root, 'codegraph-out')
    os.makedirs(out_dir, exist_ok=True)
    graph = {'root': root, 'file_count': len(nodes), 'files': nodes}
    open(os.path.join(out_dir, 'graph.json'), 'w', encoding='utf-8').write(json.dumps(graph, indent=2))
    top_files = sorted(nodes.items(), key=lambda kv: len(kv[1]['defs']), reverse=True)[:15]
    rep = [f'# CodeGraph Report ({len(nodes)} files)', '', '## Top Hub Files']
    for rel, info in top_files:
        rep.append(f"- `{rel}` ({info['lines']} lines, {len(info['defs'])} symbols)")
    open(os.path.join(out_dir, 'REPORT.md'), 'w', encoding='utf-8').write('\n'.join(rep) + '\n')
    print(f'CodeGraph built: {len(nodes)} files -> codegraph-out/graph.json')

def query(term, root='.'):
    p = os.path.join(os.path.abspath(root), 'codegraph-out', 'graph.json')
    if not os.path.exists(p):
        build(root)
    g = json.load(open(p, 'r', encoding='utf-8'))
    kw = term.lower()
    hits = 0
    for rel, info in g.get('files', {}).items():
        matched_defs = [d for d in info['defs'] if kw in d['name'].lower()]
        matched_imps = [i for i in info['imports'] if kw in i.lower()]
        if kw in rel.lower() or matched_defs or matched_imps:
            hits += 1
            d_str = ', '.join(f"{d['name']}:{d['line']}" for d in matched_defs[:6])
            print(f"{rel} ({info['lines']}L)" + (f" | defs: {d_str}" if d_str else ''))
            if hits >= 40:
                break
    if hits == 0:
        print(f'No graph matches for: {term}')

def summary(root='.'):
    p = os.path.join(os.path.abspath(root), 'codegraph-out', 'REPORT.md')
    if not os.path.exists(p):
        build(root)
    print(open(p, 'r', encoding='utf-8').read())

if __name__ == '__main__':
    cmd = sys.argv[1] if len(sys.argv) > 1 else 'summary'
    if cmd == 'build':
        build(sys.argv[2] if len(sys.argv) > 2 else '.')
    elif cmd == 'query' and len(sys.argv) > 2:
        query(sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else '.')
    else:
        summary(sys.argv[2] if len(sys.argv) > 2 else '.')
""".trimIndent() + "\n"
}
