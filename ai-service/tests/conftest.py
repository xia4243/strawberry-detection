"""pytest 共通設定 — テスト用環境変数。"""
import os
# MODEL_PATH 環境変数を未設定にすることで、テスト実行時の lazy load の挙動を制御可能。
# YoloRunner は import 時にはロードされず、`get_runner()` 呼び出し時に初めてロードされる。
os.environ.pop("MODEL_PATH", None)
