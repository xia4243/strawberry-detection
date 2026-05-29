# Realtime Camera Detection — 操作・運用ガイド / Operation Guide

リアルタイムカメラ検出 (`/camera`) 機能の使い方、技術仕様、デモ向け話術。

---

## 1. 概要 / Overview

ブラウザの内蔵カメラ／外付け USB Web カメラから映像を取得し、毎秒 1 枚のフレームを Spring Boot 経由で FastAPI YOLOv8 サービスへ送信。検出結果 (bounding box + クラス + 信頼度) をリアルタイムで `<video>` 上の overlay canvas に描画します。

| 層 | 技術 | 説明 |
|---|---|---|
| Frontend | Vue 3 + Element Plus | `/camera` ページ。`getUserMedia` でカメラ取得 → 1 秒ごとに `canvas.toBlob()` → multipart POST |
| Backend | Spring Boot 3 | `POST /v1/detect/quick` で AI サービスへ中継。DB 保存・ファイル保存なし |
| AI Service | FastAPI + YOLOv8 | 既存 `/detect` をそのまま利用 |

**設計判断**:
- WebSocket は採用していない。HTTP multipart の方が
  - フロント実装が単純
  - リバースプロキシとの相性が良い
  - YOLOv8 推論時間 (CPU 80–200 ms) を考えれば 1 fps で十分
- `/v1/detect/quick` は永続化を一切行わず、DB を肥大化させない

---

## 2. 起動手順 / Quick Start

### 2.1 開発環境

```bash
# AI service
cd D:/Project/ai-service
.\venv\Scripts\Activate.ps1
uvicorn app.main:app --host 0.0.0.0 --port 8000

# Backend
cd D:/Project/backend
./mvnw -DskipTests spring-boot:run     # → :8080

# Frontend
cd D:/Project/frontend
npm run dev                            # → :5173
```

ブラウザで `http://localhost:5173/camera` を開く。

### 2.2 動作確認

1. ページを開くと "カメラ開始" ボタンが表示される
2. クリックするとブラウザがカメラ使用許可を求めるダイアログを出す → 「許可」
3. 映像が `<video>` に表示され、約 1 秒後から bounding box が overlay に描画される
4. 右側 stats パネルで FPS / latency / 検出数が更新される

---

## 3. ブラウザ要件 / Browser Compatibility

| ブラウザ | 対応 | 備考 |
|---|---|---|
| Chrome / Edge (Chromium) | ◎ | 最も安定 |
| Firefox | ◎ | OK |
| Safari (macOS / iOS) | ◯ | `playsinline` 属性必須 (実装済) |
| Mobile Chrome / Safari | ◯ | 前後カメラ切替可能 |
| IE / Legacy Edge | × | `getUserMedia` 非対応 |

### セキュリティ要件

`getUserMedia` は **secure context** が必要です:

- ✅ `http://localhost` または `http://127.0.0.1`
- ✅ `https://...` (どんなホスト名でも)
- ❌ `http://` で他ホスト (LAN IP, ドメイン名等)

LAN 内で他端末から接続する場合は、後段のリバースプロキシで TLS 終端させてください (例: nginx + Let's Encrypt または自己署名証明書 + dev 用)。

---

## 4. パフォーマンス予測 / Performance Expectations

CPU 推論時 (本案件のターゲット):

| 解像度 | 推論時間 (YOLOv8s, AMD Ryzen 8845HS) | 推奨 interval |
|---|---|---|
| 640×480 | 80–120 ms | 500–1000 ms |
| 1280×720 | 150–250 ms | 1000–1500 ms |
| 1920×1080 | 300–500 ms | 2000–3000 ms |

- ブラウザ → backend → AI service の **ネットワーク往復が約 5–20 ms** (localhost で)
- JPEG エンコード品質 = 0.8 (ファイルサイズと精度のバランス点)
- `inFlight` フラグで前フレームが終わるまで次を送らない (推論飽和回避)

GPU を後付けする場合は推論 10–30 ms に短縮、interval を 200–300 ms まで詰められる。

---

## 5. UI 要素 / UI Elements

```
┌────────────────────────────────────────┐  ┌───────────────────┐
│                                        │  │ カメラ選択         │
│        <video> + overlay canvas        │  ├───────────────────┤
│         (16:9 アスペクト)              │  │ 推論間隔スライダ   │
│                                        │  │ 信頼度スライダ     │
└────────────────────────────────────────┘  ├───────────────────┤
[カメラ開始] [推論一時停止]                 │ Stats Panel        │
                                            │  推論 FPS          │
                                            │  遅延 (ms)         │
                                            │  累計検出数         │
                                            │  クラス pill 一覧  │
                                            └───────────────────┘
```

- **カメラ選択**: `enumerateDevices()` でカメラ列挙。複数カメラ環境では前後切替可
- **推論間隔**: 500 ms – 3000 ms (デフォ 1000 ms)
- **信頼度閾値**: 0.05 – 0.95 (デフォ 0.25)
- **Stats**: 過去 5 フレームの latency 移動平均で FPS を計算

---

## 6. 客先デモ話術 / Demo Talking Points

### 6.1 リード文 (30 秒)

> 「これは YOLOv8 をベースに弊社が学習させた、イチゴの 4 段階熟度判定モデルです。一般的なクラウド AI と違って、推論はオンプレでも動きます。今日はノート PC の CPU だけで実演します。映像は端末からサーバに送信され、約 1 秒で結果が返ります」

### 6.2 強調ポイント

1. **オンプレで動く** — クラウド送信なし、農場の閉じたネットワーク内で完結
2. **GPU 不要のデモ** — CPU 推論で 80–200 ms。GPU を入れれば 10x
3. **多言語 UI** — 日本語/中国語/英語切替に対応（出稼ぎ実習生対応想定）
4. **既存基盤と統合済み** — 同じ画面で履歴管理・PDF レポート・CSV エクスポートまで一気通貫
5. **B2B SaaS 設計** — Spring Security + JWT + RBAC で multi-tenant 想定

### 6.3 NG ワード (現状で誤魔化さない)

- ❌ 「30 FPS リアルタイム」 → ◯ 「1 fps 軽量モード、GPU 化で 10 fps+ 可能」
- ❌ 「WebSocket 双方向」 → ◯ 「HTTP ベース。WebSocket 対応はオプションで開発可能」

---

## 7. トラブルシューティング / Troubleshooting

| 症状 | 原因と対策 |
|---|---|
| 「ブラウザはカメラ API をサポートしていません」 | IE/古い Safari/HTTP-非localhost。HTTPS or localhost で再試行 |
| 「カメラのアクセスが拒否されました」 | ブラウザのアドレスバー左の鍵アイコン → カメラ許可 |
| bbox が映像とずれる | ウィンドウリサイズ後に再描画。`onResize` で自動修復 |
| latency が 1000 ms 以上 | YOLOv8s 重い → YOLOv8n に切替、または GPU 化 |
| FPS = 0 のまま | backend or AI service が落ちている。`/v1/health` で確認 |

---

## 8. 関連エンドポイント / API Endpoints

```
POST /api/v1/detect/quick
Content-Type: multipart/form-data
Body:
  file: image/jpeg or image/png (required)
  conf: float, default 0.25 (optional)
  iou:  float, default 0.45 (optional)

Response 200:
{
  "image_size": [width, height],
  "total": 7,
  "summary": { "MS": 3, "FDS": 2, "FS": 2 },
  "detections": [
    { "class_id": 0, "class_name": "MS", "class_name_jp": "成熟期",
      "confidence": 0.92, "bbox": [120, 80, 220, 200] },
    ...
  ]
}
```

Swagger: `http://localhost:8080/api/swagger-ui.html` → 「検出」タグ → "リアルタイム検出"

---

## 9. 既知の制限 / Known Limitations

1. **モバイルブラウザの省電力モード** — 画面オフで `setTimeout` が止まる場合あり (Wake Lock 未実装)
2. **音声ストリームは未取得** — `audio: false` 固定
3. **複数 client 同時接続時の AI 推論直列化** — FastAPI 側で queue 化されるため、複数同時は不利。負荷分散が必要なら AI service を複数立てて round-robin
4. **オーバーレイ ↔ video の同期** — `<video>` の DPR 変動で稀にずれる。リサイズイベントで再計算

---

## 10. 今後の拡張案 / Future Work

- WebSocket でフレーム push + 結果 stream (双方向、低遅延)
- WebRTC で P2P 推論サーバへ直接接続
- ONNX Runtime Web による完全ブラウザ内推論 (`@xenova/transformers` 風)
- Wake Lock API でモバイルスリープ防止
- Record して履歴に保存するボタン (1 フレームのみ DB へ)
