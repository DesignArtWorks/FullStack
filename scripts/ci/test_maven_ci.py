import io
import unittest
from unittest.mock import MagicMock, patch

import maven_ci

CENTRAL = ("[FATAL] Non-resolvable parent POM: Could not transfer artifact parent:pom "
           "from/to central (https://repo.maven.apache.org/maven2): "
           "status code: 429, reason phrase: Too Many Requests (429)")
WRAPPER = ("wget: Failed to fetch https://repo.maven.apache.org/maven2/"
           "org/apache/maven/apache-maven/3.8.7/apache-maven-3.8.7-bin.zip")


class RetryTests(unittest.TestCase):
    def run_case(self, attempts, expected, delays):
        with patch.object(maven_ci.time, "sleep") as sleep, \
             patch.object(maven_ci.subprocess, "Popen") as popen, \
             patch("sys.stdout", new_callable=io.StringIO):
            processes = []
            for code, output in attempts:
                proc = MagicMock()
                proc.__enter__.return_value = proc
                proc.stdout = io.StringIO(output)
                proc.wait.return_value = code
                processes.append(proc)
            popen.side_effect = processes
            self.assertEqual(maven_ci.run(["mvn", "package"]), expected)
            self.assertEqual(popen.call_count, len(attempts))
            self.assertEqual([c.args[0] for c in sleep.call_args_list], delays)

    def test_central_then_success(self):
        self.run_case([(1, CENTRAL), (0, "ok")], 0, [15])

    def test_wrapper_maven_wagon_format(self):
        line = ("[ERROR] Could not transfer artifact: transfer failed for "
                "https://repo.maven.apache.org/maven2/org/example/a.pom, "
                "status: 429 Too Many Requests")
        self.run_case([(1, line), (0, "ok")], 0, [15])

    def test_wrapper_then_success(self):
        self.run_case([(1, WRAPPER), (0, "ok")], 0, [15])

    def test_limit_and_last_exit_status(self):
        self.run_case([(1, CENTRAL), (1, CENTRAL), (7, CENTRAL)], 7, [15, 45])

    def test_permanent_failure_after_retry(self):
        self.run_case([(1, CENTRAL), (2, "COMPILATION ERROR")], 2, [15])

    def test_no_retry(self):
        for line in [CENTRAL.replace("429", "404"), CENTRAL.replace("apache.org", "invalid"),
                     "docker: too many requests 429", "Tests run: 429, Failures: 1",
                     "COMPILATION ERROR", WRAPPER.replace("apache.org", "invalid"),
                     CENTRAL + "\n[ERROR] There are test failures.",
                     "[INFO] Running example.Test\n" + CENTRAL]:
            with self.subTest(line=line):
                self.run_case([(1, line)], 1, [])

    def test_success_with_transient_message(self):
        self.run_case([(0, CENTRAL)], 0, [])


if __name__ == "__main__":
    unittest.main()
