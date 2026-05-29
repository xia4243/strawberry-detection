"""YOLO 模型推理封装。加载毕设的 best.pt，提供检测接口。"""
import os
from pathlib import Path
from typing import List, Dict, Any

# 延迟导入：让 FastAPI 在没装 torch/ultralytics 时也能起来（/health 可用，/detect 会报清晰错误）
def _lazy_imports():
    import cv2  # noqa
    import numpy as np  # noqa
    from PIL import Image  # noqa
    from ultralytics import YOLO  # noqa
    return cv2, np, YOLO


# 草莓 4 阶段成熟度类别（你毕设里的类别，按 names 顺序）
# 如果你毕设的类别顺序不同，改这里
DEFAULT_CLASS_NAMES = ["MS", "FDS", "FS", "TS"]
CLASS_NAMES_JP = {
    "MS": "成熟期 (Mature Stage)",
    "FDS": "完全成熟期 (Fully Developed)",
    "FS": "結実期 (Fruit Stage)",
    "TS": "転色期 (Turning Stage)",
}


class YoloRunner:
    """单例模式：进程启动时加载一次模型，后续推理复用。"""

    _instance = None

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super().__new__(cls)
            cls._instance._initialized = False
        return cls._instance

    def __init__(self):
        if self._initialized:
            return

        model_path = os.environ.get(
            "MODEL_PATH",
            str(Path(__file__).parent.parent / "models" / "best.pt"),
        )

        if not Path(model_path).exists():
            raise FileNotFoundError(
                f"Model file not found: {model_path}\n"
                f"请把毕设的 best.pt 放到 ai-service/models/ 目录下"
            )

        cv2, np, YOLO = _lazy_imports()
        self._cv2 = cv2
        self._np = np

        print(f"[YoloRunner] Loading model from: {model_path}")
        self.model = YOLO(model_path)
        # 拿到模型自带的类别名（如果有）
        self.class_names = (
            list(self.model.names.values())
            if hasattr(self.model, "names") and self.model.names
            else DEFAULT_CLASS_NAMES
        )
        print(f"[YoloRunner] Classes: {self.class_names}")
        self._initialized = True

    def detect(
        self,
        image_bytes: bytes,
        conf_threshold: float = 0.25,
        iou_threshold: float = 0.45,
    ) -> Dict[str, Any]:
        """
        对图片做检测。

        Args:
            image_bytes: 图片二进制
            conf_threshold: 置信度阈值
            iou_threshold: NMS IoU 阈值

        Returns:
            {
                "image_size": [w, h],
                "detections": [
                    {
                        "class_id": int,
                        "class_name": str,
                        "class_name_jp": str,
                        "confidence": float,
                        "bbox": [x1, y1, x2, y2]  # 像素坐标
                    },
                    ...
                ],
                "summary": {"MS": 3, "FS": 2, ...}  # 每类数量
            }
        """
        # bytes → numpy array (BGR)
        nparr = self._np.frombuffer(image_bytes, self._np.uint8)
        img = self._cv2.imdecode(nparr, self._cv2.IMREAD_COLOR)
        if img is None:
            raise ValueError("Failed to decode image")
        h, w = img.shape[:2]

        # 推理
        results = self.model.predict(
            source=img,
            conf=conf_threshold,
            iou=iou_threshold,
            verbose=False,
        )

        detections = []
        summary: Dict[str, int] = {}

        for result in results:
            boxes = result.boxes
            if boxes is None:
                continue
            for i in range(len(boxes)):
                class_id = int(boxes.cls[i].item())
                confidence = float(boxes.conf[i].item())
                xyxy = boxes.xyxy[i].tolist()
                class_name = (
                    self.class_names[class_id]
                    if class_id < len(self.class_names)
                    else f"class_{class_id}"
                )
                class_name_jp = CLASS_NAMES_JP.get(class_name, class_name)

                detections.append({
                    "class_id": class_id,
                    "class_name": class_name,
                    "class_name_jp": class_name_jp,
                    "confidence": round(confidence, 4),
                    "bbox": [round(x, 1) for x in xyxy],
                })
                summary[class_name] = summary.get(class_name, 0) + 1

        return {
            "image_size": [w, h],
            "detections": detections,
            "summary": summary,
            "total": len(detections),
        }

    def annotate(
        self,
        image_bytes: bytes,
        conf_threshold: float = 0.25,
        iou_threshold: float = 0.45,
    ) -> bytes:
        """对图片做检测，返回带 bbox 标注的 PNG bytes。"""
        cv2 = self._cv2
        np = self._np

        nparr = np.frombuffer(image_bytes, np.uint8)
        img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        if img is None:
            raise ValueError("Failed to decode image")

        results = self.model.predict(
            source=img,
            conf=conf_threshold,
            iou=iou_threshold,
            verbose=False,
        )

        # 类别 → BGR 颜色（与前端 DetectionCanvas 一致，成熟度青→红渐变）
        color_map = {
            "FS": (243, 150, 33),    # 青 → BGR
            "TS": (0, 152, 255),     # 橙 → BGR
            "MS": (71, 160, 67),     # 绿 → BGR
            "FDS": (53, 57, 229),    # 红 → BGR
        }
        default_color = (107, 114, 128)

        annotated = img.copy()
        for r in results:
            if r.boxes is None:
                continue
            for i in range(len(r.boxes)):
                cls_id = int(r.boxes.cls[i].item())
                conf_val = float(r.boxes.conf[i].item())
                x1, y1, x2, y2 = [int(v) for v in r.boxes.xyxy[i].tolist()]
                cls_name = self.class_names[cls_id] if cls_id < len(self.class_names) else f"c{cls_id}"
                color = color_map.get(cls_name, default_color)

                # bbox
                cv2.rectangle(annotated, (x1, y1), (x2, y2), color, 3)

                # label
                label = f"{cls_name} {conf_val*100:.0f}%"
                (tw, th), _ = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.6, 2)
                cv2.rectangle(annotated, (x1, max(0, y1 - th - 10)), (x1 + tw + 8, y1), color, -1)
                cv2.putText(
                    annotated, label, (x1 + 4, max(15, y1 - 5)),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 255, 255), 2, cv2.LINE_AA
                )

        ok, buf = cv2.imencode('.png', annotated)
        if not ok:
            raise ValueError("Failed to encode annotated image")
        return buf.tobytes()


# 启动时不立即加载，第一次调用时再加载（避免模块导入时报错）
def get_runner() -> YoloRunner:
    return YoloRunner()
