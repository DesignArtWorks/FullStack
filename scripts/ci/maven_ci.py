"""#149 FR-02. Run one Maven command, retrying only Central transfer failures."""

import re
import subprocess
import sys
import time

CENTRAL = "https://repo.maven.apache.org/maven2"
WRAPPER = re.compile(
    r"(?:wget|curl): Failed to fetch " + re.escape(CENTRAL)
    + r"/org/apache/maven/apache-maven/[\d.]+/apache-maven-[\d.]+-bin\.(?:zip|tar\.gz)"
)
PERMANENT = re.compile(
    r"COMPILATION ERROR|There are test failures|Tests run:|^\[INFO\] Running |"
    r"^\[ERROR\] (?:Failures|Errors):|Checksum validation failed|PKIX path"
)


def transfer_failure(line):
    if WRAPPER.fullmatch(line):
        return True
    return (line.startswith(("[ERROR]", "[FATAL]"))
            and CENTRAL in line
            and "Could not transfer artifact" in line
            and re.search(r"(?:status(?: code)?:?\s*|response code:?\s*)429\b", line, re.I))


def run(command):
    for delay in (15, 45, None):
        retry = blocked = False
        with subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, errors="replace") as process:
            for raw in process.stdout:
                print(raw, end="", flush=True)
                line = raw.strip()
                if transfer_failure(line):
                    retry = True
                if PERMANENT.search(line):
                    blocked = True
            status = process.wait()
        if status == 0 or blocked or not retry or delay is None:
            return status
        print(f"::warning::Maven Central transfer failed. Retrying in {delay}s.", flush=True)
        time.sleep(delay)


if __name__ == "__main__":
    sys.exit(run(sys.argv[1:]))
