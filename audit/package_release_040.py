from pathlib import Path
import hashlib
import shutil
import zipfile

REPO = Path(__file__).resolve().parents[1]
OUT = Path("/workspace/deliverables/zorykai-fishing-0.4.0-beta.1")
VERSION = "0.4.0-beta.1"
JAR_NAME = f"Zorykai-Fishing-{VERSION}.jar"


def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest()


def add_tree(archive, root, prefix, excluded=()):
    for path in sorted(root.rglob("*")):
        if path.is_file() and not any(part in excluded for part in path.parts):
            archive.write(path, prefix / path.relative_to(root))


def make_zip(path, writer):
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        writer(archive)
    with zipfile.ZipFile(path) as archive:
        bad = archive.testzip()
        if bad:
            raise RuntimeError(f"Arquivo corrompido no ZIP: {bad}")


OUT.mkdir(parents=True, exist_ok=True)
jar = REPO / "build" / "libs" / JAR_NAME
shutil.copy2(jar, OUT / JAR_NAME)

config_zip = OUT / "zorykai-fishing-configuracoes-0.4.0.zip"
make_zip(config_zip, lambda z: (
    add_tree(z, REPO / "config" / "zorykai-fishing", Path("config/zorykai-fishing"), {"areas", "backups"}),
    add_tree(z, REPO / "examples" / "areas-v2", Path("examples/areas-v2")),
    z.write(REPO / "docs" / "ATUALIZACAO_0.4.0.md", "ATUALIZACAO_0.4.0.md"),
    z.write(REPO / "docs" / "INSTALACAO_RAPIDA.md", "INSTALACAO_RAPIDA.md"),
))

source_zip = OUT / "zorykai-fishing-codigo-0.4.0.zip"
def source_writer(z):
    for name in ("src", "config", "examples", "docs", "planning", "gradle"):
        root = REPO / name
        if root.exists():
            add_tree(z, root, Path(name), {"logs", "backups"})
    for name in ("build.gradle", "settings.gradle", "gradlew", "gradlew.bat", "README.md", "LICENSE"):
        path = REPO / name
        if path.exists():
            z.write(path, name)
make_zip(source_zip, source_writer)

full_zip = OUT / f"zorykai-fishing-{VERSION}-completo.zip"
def full_writer(z):
    z.write(OUT / JAR_NAME, JAR_NAME)
    z.write(config_zip, config_zip.name)
    z.write(source_zip, source_zip.name)
    z.write(REPO / "docs" / "INSTALACAO_RAPIDA.md", "INSTALACAO_RAPIDA.md")
    z.write(REPO / "docs" / "ATUALIZACAO_0.4.0.md", "ATUALIZACAO_0.4.0.md")
    z.write(REPO / "docs" / "VALIDACAO_0.4.0.md", "VALIDACAO_0.4.0.md")
make_zip(full_zip, full_writer)

artifacts = [OUT / JAR_NAME, full_zip, config_zip, source_zip]
(OUT / "SHA256SUMS").write_text("".join(f"{sha256(p)}  {p.name}\n" for p in artifacts), encoding="utf-8")
shutil.copy2(REPO / "docs" / "INSTALACAO_RAPIDA.md", OUT / "INSTALACAO_RAPIDA.md")
shutil.copy2(REPO / "docs" / "VALIDACAO_0.4.0.md", OUT / "VALIDACAO_0.4.0.md")
for artifact in artifacts:
    print(f"{sha256(artifact)}  {artifact.name}")
