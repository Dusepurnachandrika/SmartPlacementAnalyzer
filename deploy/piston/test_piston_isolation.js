const assert = require("assert");
const http = require("http");
const net = require("net");

const LANGUAGE = "javascript";
const VERSION = "20.11.1";

async function requestJson(path, payload) {
    return new Promise((resolve, reject) => {
        const request = http.request(
            {
                host: "127.0.0.1",
                port: 2000,
                path,
                method: payload === undefined ? "GET" : "POST",
                headers: payload === undefined ? {} : { "Content-Type": "application/json" },
            },
            (response) => {
                let body = "";
                response.setEncoding("utf8");
                response.on("data", (chunk) => { body += chunk; });
                response.on("end", () => {
                    if (response.statusCode < 200 || response.statusCode >= 300) {
                        reject(new Error(`${path} returned HTTP ${response.statusCode}: ${body}`));
                        return;
                    }
                    try {
                        resolve(JSON.parse(body));
                    } catch (error) {
                        reject(error);
                    }
                });
            },
        );
        request.on("error", reject);
        if (payload !== undefined) {
            request.write(JSON.stringify(payload));
        }
        request.end();
    });
}

async function execute(source, runTimeout = 3000) {
    return requestJson("/api/v2/execute", {
        language: LANGUAGE,
        version: VERSION,
        files: [{ name: "main.js", content: source }],
        stdin: "",
        compile_timeout: 10000,
        run_timeout: runTimeout,
        compile_memory_limit: 536870912,
        run_memory_limit: 134217728,
    });
}

async function test(name, callback) {
    await callback();
    console.log(`PASS ${name}`);
}

async function main() {
    await test("requested runtime is installed", async () => {
        const runtimes = await requestJson("/api/v2/runtimes");
        assert.ok(runtimes.some((item) => item.language === LANGUAGE && item.version === VERSION));
    });

    await test("API environment is not forwarded to user code", async () => {
        const result = await execute(
            "console.log(process.env.PISTON_AUDIT_SENTINEL || 'not-forwarded');",
        );
        assert.strictEqual(result.run.code, 0);
        assert.strictEqual(result.run.stdout, "not-forwarded\n");
    });

    await test("jobs do not share working files", async () => {
        const first = await execute(
            "require('fs').writeFileSync('isolation-marker.txt', 'private'); console.log('written');",
        );
        const second = await execute(
            "console.log(require('fs').existsSync('isolation-marker.txt'));",
        );
        assert.strictEqual(first.run.stdout, "written\n");
        assert.strictEqual(second.run.stdout, "false\n");
    });

    await test("user code cannot reach the Piston API loopback port", async () => {
        const source = `
const net = require('net');
try {
  const socket = net.createConnection({ host: '127.0.0.1', port: 2000 });
  socket.setTimeout(500);
  socket.on('connect', () => { console.log('reachable'); socket.destroy(); });
  socket.on('error', () => console.log('blocked'));
  socket.on('timeout', () => { console.log('blocked'); socket.destroy(); });
} catch (_) {
  console.log('blocked');
}
`;
        const result = await execute(source);
        assert.strictEqual(result.run.code, 0);
        assert.strictEqual(result.run.stdout, "blocked\n");
    });

    await test("run timeout kills a bounded CPU loop", async () => {
        const result = await execute("while (true) {}", 1500);
        assert.strictEqual(result.run.signal, "SIGKILL");
    });
}

main().catch((error) => {
    console.error(error);
    process.exitCode = 1;
});
