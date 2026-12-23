"""Exercise the actual candidate Docker image against a local weather API fixture (Linux)."""
import http.server
import json
import subprocess
import socket
import sys
import threading
import time
import unittest
import urllib.error
import urllib.parse
import urllib.request
import uuid

IMAGE = sys.argv.pop(1)
NAME = "weather-e2e-" + uuid.uuid4().hex[:12]
with socket.socket() as sock:
    sock.bind(("127.0.0.1", 0))
    PORT = sock.getsockname()[1]


class Fixture(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        query = urllib.parse.urlsplit(self.path)
        params = urllib.parse.parse_qs(query.query)
        if (query.path != "/v2/forecast"
                or self.headers.get("X-Yandex-Weather-Key") != "fixture"):
            self.send_error(403)
            return
        if params != {"lat": ["55.75"], "lon": ["37.62"], "limit": ["2"]}:
            self.send_error(503)
            return
        data = json.dumps({
            "fact": {"temp": -3},
            "forecasts": [
                {"parts": {"day": {"temp_avg": -2}}},
                {"parts": {"day": {"temp_avg": 13}}},
                {"parts": {"day": {"temp_avg": 100}}},
            ],
        }).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *_):
        pass


def get(path):
    try:
        with urllib.request.urlopen(f"http://127.0.0.1:{PORT}{path}", timeout=5) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        with error:
            return error.code, json.load(error)


class WeatherE2E(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        fixture = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Fixture)
        thread = threading.Thread(target=fixture.serve_forever, daemon=True)
        thread.start()
        cls.addClassCleanup(fixture.server_close)
        cls.addClassCleanup(fixture.shutdown)
        cls.addClassCleanup(cls.remove_container)
        url = f"http://127.0.0.1:{fixture.server_port}/v2/forecast"
        subprocess.run([
            "docker", "run", "--detach", "--name", NAME, "--network", "host",
            "-e", "YANDEX_WEATHER_API_KEY=fixture",
            "-e", f"YANDEX_WEATHER_API_URL={url}",
            "-e", "YANDEX_WEATHER_API_TIMEOUT=3000",
            "-e", f"WEATHER_PORT={PORT}",
            IMAGE,
        ], check=True, stdout=subprocess.DEVNULL)
        deadline = time.monotonic() + 30
        while time.monotonic() < deadline:
            try:
                if get("/health") == (200, {"status": "ok"}):
                    return
            except (OSError, ValueError):
                pass
            time.sleep(1)
        raise RuntimeError("The candidate container did not become ready")

    @staticmethod
    def remove_container():
        subprocess.run(["docker", "logs", "--tail", "30", NAME], check=False)
        subprocess.run(["docker", "rm", "-f", NAME], check=False,
                       stdout=subprocess.DEVNULL)

    def test_weather_forecast(self):
        status, response = get("/weather?lat=55.75&lon=37.62&limit=2")
        self.assertEqual(200, status)
        self.assertEqual({
            "currentTemperature": -3,
            "averageForecastTemperature": 5.5,
            "forecastDays": 2,
        }, response)

    def test_invalid_input(self):
        status, response = get("/weather?lat=NaN&lon=37.62&limit=2")
        self.assertEqual(400, status)
        self.assertIn("error", response)

    def test_upstream_error(self):
        status, response = get("/weather?lat=0&lon=0&limit=2")
        self.assertEqual(502, status)
        self.assertIn("error", response)


if __name__ == "__main__":
    unittest.main(verbosity=2)
