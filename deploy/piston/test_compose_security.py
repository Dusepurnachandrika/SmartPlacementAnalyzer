import json
import subprocess
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
COMPOSE_FILE = ROOT / "deploy" / "piston" / "compose.yaml"
GATEWAY_CONFIG = ROOT / "deploy" / "piston" / "gateway.nginx.conf.example"
WORKER_ENV_TEMPLATE = ROOT / "deploy" / "piston" / "worker.env.example"
DEPLOYMENT_GUIDE = ROOT / "deploy" / "piston" / "dedicated-vm-deployment.md"


def load_compose_config():
    result = subprocess.run(
        [
            "docker",
            "compose",
            "-f",
            str(COMPOSE_FILE),
            "config",
            "--format",
            "json",
        ],
        cwd=ROOT,
        check=True,
        capture_output=True,
        text=True,
    )
    return json.loads(result.stdout)


class PistonComposeSecurityTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.config = load_compose_config()
        cls.service = cls.config["services"]["piston"]

    def test_image_is_pinned_to_a_registry_digest(self):
        image = self.service["image"]
        self.assertRegex(image, r"^ghcr\.io/engineer-man/piston@sha256:[a-f0-9]{64}$")
        self.assertNotIn(":latest", image)

    def test_root_filesystem_and_container_resources_are_bounded(self):
        self.assertTrue(self.service["read_only"])
        self.assertEqual(3 * 1024**3, int(self.service["mem_limit"]))
        self.assertEqual(2, float(self.service["cpus"]))
        self.assertEqual(512, self.service["pids_limit"])
        tmpfs_targets = {mount.split(":", 1)[0] for mount in self.service["tmpfs"]}
        self.assertEqual({"/tmp", "/piston", "/run", "/var/local"}, tmpfs_targets)

    def test_runtime_api_is_private_and_user_code_networking_is_disabled(self):
        self.assertNotIn("ports", self.service)
        self.assertTrue(self.config["networks"]["piston-private"]["internal"])
        self.assertEqual("true", self.service["environment"]["PISTON_DISABLE_NETWORKING"])
        self.assertEqual("2", self.service["environment"]["PISTON_MAX_CONCURRENT_JOBS"])

    def test_only_runtime_packages_are_persisted_and_no_secrets_are_configured(self):
        mounts = self.service["volumes"]
        self.assertEqual(1, len(mounts))
        self.assertEqual("volume", mounts[0]["type"])
        self.assertEqual("/piston/packages", mounts[0]["target"])
        self.assertFalse(
            any(
                marker in key.upper()
                for key in self.service["environment"]
                for marker in ("SECRET", "PASSWORD", "TOKEN", "API_KEY")
            )
        )

    def test_privileged_requirement_is_explicit(self):
        self.assertTrue(self.service["privileged"])
        deployment_guide = DEPLOYMENT_GUIDE.read_text(encoding="utf-8")
        self.assertIn("Production deployment is blocked until an unprivileged Isolate configuration", deployment_guide)

    def test_gateway_requires_client_certificates_and_a_crl(self):
        gateway_config = GATEWAY_CONFIG.read_text(encoding="utf-8")
        worker_env = WORKER_ENV_TEMPLATE.read_text(encoding="utf-8")
        crl_path = "/run/secrets/piston-backend-client-ca.crl"

        self.assertIn("ssl_verify_client on;", gateway_config)
        self.assertIn(f"ssl_crl {crl_path};", gateway_config)
        self.assertIn(f"PISTON_GATEWAY_CLIENT_CRL_FILE={crl_path}", worker_env)


if __name__ == "__main__":
    unittest.main()
