"""
基础健康检查测试。
不需要 best.pt 模型即可跑（YoloRunner 是 lazy 初始化）。
"""
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_root_returns_endpoints_list():
    """ルート / は endpoint 一覧を返す。"""
    resp = client.get("/")
    assert resp.status_code == 200
    body = resp.json()
    assert "service" in body
    assert "endpoints" in body
    assert "detect" in body["endpoints"]
    assert "annotate" in body["endpoints"]


def test_health_endpoint_responds():
    """/health は 200 を返す（model_loaded は環境次第）。"""
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert "status" in body
    assert "model_loaded" in body
    # status は "ok" または "error: ..." のいずれか
    assert isinstance(body["status"], str)


def test_detect_rejects_non_image():
    """/detect は image 以外を拒否する。"""
    resp = client.post(
        "/detect",
        files={"file": ("test.txt", b"not an image", "text/plain")},
    )
    assert resp.status_code == 400
    assert "image" in resp.json().get("detail", "").lower()


def test_detect_rejects_empty_file():
    """/detect は空ファイルを拒否する。"""
    resp = client.post(
        "/detect",
        files={"file": ("empty.jpg", b"", "image/jpeg")},
    )
    assert resp.status_code == 400
