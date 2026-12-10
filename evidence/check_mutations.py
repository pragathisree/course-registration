"""Negative controls: compile and run intentionally broken variants in temporary directories."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SERVICE = ROOT / 'src/main/java/com/assessment/service/CourseRegistrationService.java'
SOURCE = SERVICE.read_text(encoding='utf-8')
TEST = ROOT / 'src/test/java/com/assessment/RegistrationScenarios.java'
OTHER = [str(p) for p in (ROOT / 'src/main/java').rglob('*.java') if p != SERVICE]
MUTATIONS = [
    ('overbook one seat', 'enrolled.size() < course.capacity()', 'enrolled.size() <= course.capacity()'),
    ('promote an ineligible learner', 'if (eligible.contains(next)) {', 'if (true) {'),
    ('promote most recently waiting first', 'String next = iterator.next();\n            iterator.remove();',
     'String next = new java.util.ArrayList<>(waiting).get(waiting.size() - 1);\n            waiting.remove(next);\n            iterator = waiting.iterator();'),
    ('omit waitlist removal on promotion', 'iterator.remove();', '// deliberately omitted'),
]

for name, old, new in MUTATIONS:
    assert SOURCE.count(old) == 1, f'Unexpected mutation location: {name}'
    with tempfile.TemporaryDirectory() as directory:
        tmp = Path(directory)
        (tmp / 'CourseRegistrationService.java').write_text(SOURCE.replace(old, new), encoding='utf-8')
        subprocess.run(['javac', '--release', '17', '-d', str(tmp), *OTHER, str(tmp / 'CourseRegistrationService.java'), str(TEST)], check=True, timeout=30)
        run = subprocess.run(['java', '-cp', str(tmp), 'com.assessment.RegistrationScenarios'], capture_output=True, text=True, timeout=30)
        if run.returncode == 0 or 'AssertionError: FAIL ' not in run.stderr:
            raise SystemExit(f'FAIL: {name} was not detected by an assertion')
        failure = next(line.strip() for line in run.stderr.splitlines() if 'AssertionError: FAIL ' in line)
        print(f'DETECTED {name}: {failure}')
print(f'All {len(MUTATIONS)} deliberately broken variants detected; submitted source unchanged.')
