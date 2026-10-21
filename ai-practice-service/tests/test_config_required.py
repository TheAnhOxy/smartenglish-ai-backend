import os
import shutil
import subprocess
import sys
import tempfile
import unittest

class TestConfigRequired(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.mkdtemp()
        self.config_src = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "config.py"))
        self.config_dst = os.path.join(self.temp_dir, "config.py")
        shutil.copy2(self.config_src, self.config_dst)

    def tearDown(self):
        shutil.rmtree(self.temp_dir, ignore_errors=True)

    def run_config_with_env(self, env_vars: dict) -> subprocess.CompletedProcess:
        # Construct clean environment containing only SYSTEMROOT / PATH and test env
        clean_env = {
            "SYSTEMROOT": os.environ.get("SYSTEMROOT", "C:\\Windows"),
            "PATH": os.environ.get("PATH", ""),
            "PYTHONPATH": self.temp_dir,
        }
        clean_env.update(env_vars)
        return subprocess.run(
            [sys.executable, "-c", "import config"],
            cwd=self.temp_dir,
            env=clean_env,
            capture_output=True,
            text=True,
        )

    def test_fails_when_all_required_missing(self):
        res = self.run_config_with_env({})
        self.assertNotEqual(res.returncode, 0)
        self.assertIn("Missing required environment variables", res.stderr)
        self.assertIn("JWT_SECRET", res.stderr)
        self.assertIn("GEMINI_API_KEY", res.stderr)
        self.assertIn("DB_HOST", res.stderr)
        self.assertIn("DB_USER", res.stderr)
        self.assertIn("DB_PASSWORD", res.stderr)

    def test_fails_when_jwt_secret_too_short(self):
        env = {
            "JWT_SECRET": "short-secret",
            "GEMINI_API_KEY": "valid_gemini_api_key_test_123456",
            "DB_HOST": "localhost",
            "DB_USER": "testuser",
            "DB_PASSWORD": "testpassword",
        }
        res = self.run_config_with_env(env)
        self.assertNotEqual(res.returncode, 0)
        self.assertIn("JWT_SECRET must be at least 32 characters", res.stderr)

    def test_fails_when_jwt_secret_has_placeholder(self):
        env = {
            "JWT_SECRET": "CHANGE_ME_PLEASE_REPLACE_WITH_SECURE_TOKEN_32CHARS",
            "GEMINI_API_KEY": "valid_gemini_api_key_test_123456",
            "DB_HOST": "localhost",
            "DB_USER": "testuser",
            "DB_PASSWORD": "testpassword",
        }
        res = self.run_config_with_env(env)
        self.assertNotEqual(res.returncode, 0)
        self.assertIn("must not contain placeholder 'CHANGE_ME'", res.stderr)

    def test_fails_when_db_password_has_placeholder(self):
        env = {
            "JWT_SECRET": "a_very_long_valid_secret_key_exceeding_32_characters_12345",
            "GEMINI_API_KEY": "valid_gemini_api_key_test_123456",
            "DB_HOST": "localhost",
            "DB_USER": "testuser",
            "DB_PASSWORD": "CHANGE_ME_DATABASE_PASSWORD",
        }
        res = self.run_config_with_env(env)
        self.assertNotEqual(res.returncode, 0)
        self.assertIn("DB_PASSWORD must be changed from placeholder 'CHANGE_ME'", res.stderr)

    def test_succeeds_with_valid_env(self):
        env = {
            "JWT_SECRET": "a_very_long_valid_secret_key_exceeding_32_characters_12345",
            "GEMINI_API_KEY": "valid_gemini_api_key_test_123456",
            "DB_HOST": "localhost",
            "DB_USER": "testuser",
            "DB_PASSWORD": "testpassword123",
        }
        res = self.run_config_with_env(env)
        self.assertEqual(res.returncode, 0, f"Expected success but got stderr: {res.stderr}")

if __name__ == "__main__":
    unittest.main()
