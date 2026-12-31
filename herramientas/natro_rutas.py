#!/usr/bin/env python3
# FreedomMacro. Licencia GPL-3.0 o posterior; ver LICENSE.
"""Convierte las rutas de Natro Macro (AutoHotkey) al formato de FreedomMacro.

Uso: natro_rutas.py CARPETA_DE_NATRO > android/app/src/main/resources/app/freedommacro/core/natro.txt

Falla ante cualquier línea que no entienda: una ruta traducida a medias dejaría al personaje en otro sitio.
"""
import re, subprocess, sys
from pathlib import Path

FIELDS = dict(PINE_TREE="pinetree", BLUE_FLOWER="blueflower", BAMBOO="bamboo", STUMP="stump", SUNFLOWER="sunflower", DANDELION="dandelion",
              MUSHROOM="mushroom", CLOVER="clover", STRAWBERRY="strawberry", SPIDER="spider", PINEAPPLE="pineapple", CACTUS="cactus",
              PUMPKIN="pumpkin", ROSE="rose", MOUNTAIN_TOP="mountaintop", PEPPER="pepper", COCONUT="coconut")
PICKUPS = dict(WEALTH_CLOCK="gtc-clock", BLUE_BOOSTER="gtb-blue", HONEY="gtc-honeydis", TREAT="gtc-treatdis", BLUEBERRY="gtc-blueberrydis",
               STRAWBERRY="gtc-strawberrydis", COCONUT="gtc-coconutdis", ANT_PASS="gtc-antpass", ROBO_PASS="gtc-robopass",
               ROYAL_JELLY="gtc-royaljellydis", RED_BOOSTER="gtb-red", WHITE_BOOSTER="gtb-mountain")
KEYS = dict(fwdkey="W", leftkey="A", backkey="S", rightkey="D", rotleft="COMMA", rotright="PERIOD", rotup="PAGE_UP", rotdown="PAGE_DOWN",
            e="E", sc_e="E", space="SPACE", sc_space="SPACE")


def key(name): return KEYS[name.lower()]


def tiles(expr):
    """Número, o el que depende del hueco de la colmena («74.4-9.2h»)."""
    m = re.fullmatch(r"([\d.]+)\*\((\d+)-HiveSlot\)\s*\+\s*([\d.]+)", expr)
    if m:
        k, n, b = map(float, m.groups())
        return f"{k * n + b:g}-{k:g}h"
    return f"{float(expr):g}"


def send(arg):
    # «"{e up}{" LeftKey " down}"» -> «{e up}{LeftKey down}». «{FwdKey down}» dentro de las comillas no es una tecla: AutoHotkey no la envía
    parts = re.findall(r'"([^"]*)"|(\w+)', arg)
    assert re.fullmatch(r'\s*(("[^"]*"|\w+)\s*)+', arg), arg
    text = "".join(lit if name == "" else "$" + name for lit, name in parts)
    out = []
    for m in re.finditer(r"\{([^}]*)\}|(.)", text):
        assert m.group(2) is None, arg
        name, *how = m.group(1).split()
        if name.lower().endswith("key") and not name.startswith("$"): continue
        k = key(name.lstrip("$"))
        how = how[0].lower() if how else "1"
        out.append("+" + k if how == "down" else "-" + k if how == "up" else f"{k}*{int(how)}")
    return out


def line(s):
    if m := re.fullmatch(r"nm_walk\((.+?),\s*(\w+)(?:,\s*(\w+))?\)", s, re.I):
        ks = [key(k) for k in m.groups()[1:] if k]
        return ["+" + k for k in ks] + ["a" + tiles(m[1])] + ["-" + k for k in ks]
    if m := re.fullmatch(r"walk\((.+)\)", s, re.I): return ["a" + tiles(m[1])]
    if m := re.fullmatch(r"(?:hypersleep\((\d+)\)|sleep (\d+))", s, re.I): return ["s" + (m[1] or m[2])]
    if re.fullmatch(r"nm_gotoramp\(\)", s, re.I): return ["rampa"]
    if re.fullmatch(r"nm_gotocannon\(\)", s, re.I): return ["canon"]
    if m := re.fullmatch(r"send (.+)", s, re.I): return send(m[1])
    raise SystemExit(f"línea sin traducir: {s}")


def clean(steps):
    """Quita pulsar lo ya pulsado y soltar lo ya suelto: en AutoHotkey no hacen nada."""
    held, out = set(), []
    for s in steps:
        if s[0] in "+-" and (s[1:] in held) == (s[0] == "+"): continue
        if s[0] == "+": held.add(s[1:])
        if s[0] == "-": held.remove(s[1:])
        out.append(s)
    assert not held, steps
    return out


def convert(path):
    """Devuelve ({'c': …, 'a': …}, créditos). «c» pide cañón o 25 abejas; «a» sirve siempre."""
    text = path.read_text(encoding="utf-8-sig")
    credit = [c.strip() for c in re.findall(r"^\s*;(.*(?:path|edit).*)$", text, re.M | re.I)]
    out, where, waiting = {}, "ca", None
    for s in text.splitlines():
        s = re.sub(r"\s*;.*", "", s).strip()
        if not s or s == "{": continue
        if m := re.fullmatch(r"if (.+?)\s*\{?", s, re.I):
            cond = m[1].replace(" ", "").lower()
            where = "a" if cond == '(movemethod="walk")' else "c" if "cannon" in cond or cond == "(hivebees>25)" else None
            assert where, s
        elif re.fullmatch(r"\}?\s*else\s*\{?", s, re.I): where = "a" if waiting == "c" else "c"
        elif s == "}": waiting, where = where, "ca"
        else:
            for v in where: out.setdefault(v, []).extend(line(s))
        if where != "ca": waiting = where
    if out["c"] == out.get("a"): del out["a" if "canon" in out["c"] else "c"]
    assert "canon" not in out.get("a", []), path
    return {v: clean(steps) for v, steps in out.items()}, credit


def main():
    root = Path(sys.argv[1])
    commit = subprocess.run(["git", "-C", root, "log", "-1", "--format=%H"], capture_output=True, text=True, check=True).stdout.strip()
    repo = subprocess.run(["git", "-C", root, "remote", "get-url", "origin"], capture_output=True, text=True, check=True).stdout.strip().removesuffix(".git")
    print(f"""# Rutas de Natro Macro. Copyright © Natro Team (https://github.com/NatroTeam). Licencia GPL-3.0 o posterior; ver LICENSE.
# Modificadas: traducidas de AutoHotkey por herramientas/natro_rutas.py desde {repo} {commit}.
# No editar a mano.
#
# nombre variante pasos. Variante: c = con cañón o 25 abejas, a = andando.
# Pasos: +T pulsa, -T suelta, T*n toca n veces, sN espera N ms, aN anda N casillas (4 studs) con lo que esté pulsado; «h» es el
# hueco de la colmena. «rampa» y «canon» son los trayectos comunes. Todas empiezan en la colmena, mirando hacia ella.""")
    files = [("campo." + f, "gtf-" + n) for f, n in FIELDS.items()] + [("maceta." + f, "gtp-" + n) for f, n in FIELDS.items()]
    files += [("recoger." + p, n) for p, n in PICKUPS.items()]
    for name, file in files:
        out, credit = convert(root / "paths" / (file + ".ahk"))
        print(f"# {file}.ahk" + "".join("; " + c for c in credit))
        for v in sorted(out, reverse=True): print(name, v, " ".join(out[v]))

    print("# natro_macro.ahk: slotMove. De la entrada a cada colmena, mirando hacia ellas")
    source = (root / "submacros/natro_macro.ahk").read_text(encoding="utf-8-sig")
    block = re.search(r"^slotMove := \[\s*(.*?)^\]", source, re.M | re.S)[1]
    rows = re.findall(r"^\s*\[(.*)\],?\s*$", block, re.M)
    assert len(rows) == 6
    for i, row in enumerate(rows, 1):
        steps = []
        for dirs, dist in re.findall(r'\{dir:(\[[^\]]*\]|"\w+"), dist:([\d.]+)\}', row):
            ks = [key(d + "Key") for d in re.findall(r"\w+", dirs)]
            steps += ["+" + k for k in ks] + ["a" + dist] + ["-" + k for k in ks]
        print(f"hueco.{i} a", " ".join(steps))


main()
