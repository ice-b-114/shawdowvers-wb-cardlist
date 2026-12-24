"""拉取影之诗：超凡世界官方卡表（chs / cht），合并分页后输出 JSON。

用法:
    python fetch_cards.py                      # 默认拉取 chs、cht，输出到 data/
    python fetch_cards.py --langs cht --out out
仅依赖标准库。
"""
import argparse
import hashlib
import json
import sys
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

BASE_URL = "https://shadowverse-wb.com/web/CardList/cardList"
USER_AGENT = "Mozilla/5.0 (compatible; svwb-card-fetcher/1.0)"
DICT_KEYS = ("cards", "card_details", "tribe_names", "card_set_names",
             "skill_names", "skill_replace_text_names")


OPENER = urllib.request.build_opener()


def fetch_page(lang: str, offset: int, retries: int = 4) -> dict:
    query = urllib.parse.urlencode({"offset": offset, "include_token": 1})
    req = urllib.request.Request(
        f"{BASE_URL}?{query}",
        headers={"lang": lang, "User-Agent": USER_AGENT, "Accept": "application/json"},
    )
    last_err = None
    for attempt in range(retries):
        try:
            with OPENER.open(req, timeout=30) as resp:
                body = json.loads(resp.read().decode("utf-8"))
            code = body.get("data_headers", {}).get("result_code")
            if code != 1 or "data" not in body:
                raise RuntimeError(f"接口返回异常 result_code={code}（可能在维护）")
            return body["data"]
        except Exception as e:  # noqa: BLE001
            last_err = e
            time.sleep(1.5 * (attempt + 1))
    raise RuntimeError(f"lang={lang} offset={offset} 拉取失败: {last_err}")


def merge_specific_effect(acc: dict, value) -> None:
    # 没有特殊效果的分页返回 []，不能因此重置前面分页的字典。
    if value is None or value == []:
        return
    if not isinstance(value, dict):
        raise ValueError(f"无法识别的特殊效果格式: {type(value).__name__}")
    acc.update(value)


def validate_effects(data: dict) -> None:
    effects = data["specific_effect_card_info"]
    missing = [(cid, eid) for cid, relation in data["cards"].items()
               for eid in relation.get("specific_effect_card_ids") or []
               if not (effects.get(str(eid), {}).get("skill_text") or "").strip()]
    if missing:
        raise ValueError(f"缺失特殊效果 {len(missing)} 条 (卡牌ID, 效果ID): {missing[:10]}")


def fetch_language(lang: str, workers: int) -> dict:
    first = fetch_page(lang, 0)
    total = first["count"]
    step = len(first["sort_card_id_list"])
    if step == 0:
        raise RuntimeError(f"lang={lang} 首页为空")
    offsets = list(range(step, total, step))
    print(f"[{lang}] 共 {total} 张，每页 {step}，需再拉 {len(offsets)} 页", flush=True)

    with ThreadPoolExecutor(max_workers=workers) as pool:
        rest = list(pool.map(lambda o: fetch_page(lang, o), offsets))

    merged = {k: {} for k in DICT_KEYS}
    merged["sort_card_id_list"] = []
    merged["specific_effect_card_info"] = {}
    merged["stats_list"] = first.get("stats_list")

    for page in [first] + rest:
        for k in DICT_KEYS:
            merged[k].update(page.get(k) or {})
        for cid in page["sort_card_id_list"]:
            if cid not in merged["sort_card_id_list"]:
                merged["sort_card_id_list"].append(cid)
        merge_specific_effect(merged["specific_effect_card_info"], page.get("specific_effect_card_info"))

    listed = len(merged["sort_card_id_list"])
    missing = [c for c in merged["sort_card_id_list"] if str(c) not in merged["card_details"]]
    if listed != total or missing:
        raise RuntimeError(f"lang={lang} 校验失败: count={total} 实际={listed} 缺详情={missing[:5]}")

    merged["count"] = total
    validate_effects(merged)
    print(f"[{lang}] 完成: {listed} 张（含衍生卡详情共 {len(merged['card_details'])} 条）", flush=True)
    return merged


def publish(out: Path, tables: dict) -> None:
    # 版本按语言独立记录。只在卡表内容改变时更新 UTC Unix 秒，避免每日空提交。
    manifest = out / "version.json"
    versions = json.loads(manifest.read_text(encoding="utf-8")) if manifest.exists() else {}
    now = int(time.time())
    files = {}
    for lang, data in tables.items():
        payload = json.dumps(data, ensure_ascii=False, separators=(",", ":"), sort_keys=True).encode()
        digest = hashlib.sha256(payload).hexdigest()
        previous = versions.get(lang, {})
        if previous.get("sha256") != digest:
            if data["count"] < previous.get("count", 0):
                raise ValueError(f"[{lang}] 卡牌数减少，取消发布")
            if now <= previous.get("updated_at", 0):
                raise ValueError(f"[{lang}] 更新时间未递增，请检查时钟后重试")
            versions[lang] = {"count": data["count"], "updated_at": now, "sha256": digest}
        files[out / f"cards_{lang}.json"] = payload

    # 两种语言都通过校验后再写入，最后替换版本文件；单语言抓取保留其他语言的版本。
    files[manifest] = json.dumps(versions, sort_keys=True, indent=2).encode()
    for path, payload in files.items():
        if path.exists() and path.read_bytes() == payload:
            continue
        tmp = path.with_suffix(".json.tmp")
        tmp.write_bytes(payload)
        tmp.replace(path)
        print(f"已写入 {path} ({len(payload)} bytes)")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--langs", nargs="+", default=["chs", "cht"])
    ap.add_argument("--out", default="data")
    ap.add_argument("--workers", type=int, default=4)
    ap.add_argument("--no-proxy", action="store_true", help="忽略系统代理直连")
    args = ap.parse_args()

    if args.no_proxy:
        global OPENER
        OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))

    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    tables = {lang: fetch_language(lang, args.workers) for lang in args.langs}
    publish(out, tables)
    return 0


if __name__ == "__main__":
    sys.exit(main())
