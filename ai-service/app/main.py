"""FastAPI 入口。Spring Boot 后端调用此服务做 YOLO 推理。"""
import io
from fastapi import FastAPI, File, UploadFile, HTTPException, Form
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from typing import List, Dict, Any

from app.yolo_runner import get_runner


app = FastAPI(
    title="Strawberry Detection AI Service",
    description="YOLOv8-based multi-stage strawberry ripeness detection",
    version="1.0.0",
)

# 开发期允许所有源（生产环境改成 Spring Boot 后端的地址）
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


class HealthResponse(BaseModel):
    status: str
    model_loaded: bool


@app.get("/health", response_model=HealthResponse)
async def health():
    """健康检查。Spring Boot 启动时会 ping 这里。"""
    try:
        runner = get_runner()
        return HealthResponse(status="ok", model_loaded=True)
    except Exception as e:
        return HealthResponse(status=f"error: {str(e)}", model_loaded=False)


@app.post("/detect")
async def detect(
    file: UploadFile = File(...),
    conf: float = Form(0.25),
    iou: float = Form(0.45),
) -> Dict[str, Any]:
    """
    YOLO 检测主接口。

    Spring Boot 用 multipart/form-data POST 图片到这里。

    Args:
        file: 图片文件（jpg/png）
        conf: 置信度阈值（默认 0.25）
        iou: NMS IoU 阈值（默认 0.45）

    Returns:
        {
            "image_size": [w, h],
            "total": 5,
            "summary": {"MS": 3, "FS": 2},
            "detections": [...]
        }
    """
    if not file.content_type or not file.content_type.startswith("image/"):
        raise HTTPException(
            status_code=400,
            detail=f"Expected image file, got content-type: {file.content_type}",
        )

    image_bytes = await file.read()
    if len(image_bytes) == 0:
        raise HTTPException(status_code=400, detail="Empty file")
    if len(image_bytes) > 20 * 1024 * 1024:
        raise HTTPException(status_code=413, detail="File too large (max 20 MB)")

    try:
        runner = get_runner()
        result = runner.detect(
            image_bytes=image_bytes,
            conf_threshold=conf,
            iou_threshold=iou,
        )
        return result
    except FileNotFoundError as e:
        raise HTTPException(status_code=503, detail=str(e))
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Inference failed: {str(e)}")


@app.post("/annotate")
async def annotate(
    file: UploadFile = File(...),
    conf: float = Form(0.25),
    iou: float = Form(0.45),
):
    """返回带 bbox 标注的图（PNG）。Spring Boot 用这个生成"可下载的成品图"。"""
    image_bytes = await file.read()
    try:
        runner = get_runner()
        annotated = runner.annotate(image_bytes, conf, iou)
        return StreamingResponse(
            io.BytesIO(annotated),
            media_type="image/png",
            headers={"Content-Disposition": f'inline; filename="annotated.png"'},
        )
    except FileNotFoundError as e:
        raise HTTPException(status_code=503, detail=str(e))
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Annotation failed: {str(e)}")


@app.get("/")
async def root():
    return {
        "service": "Strawberry Detection AI",
        "endpoints": {
            "health": "GET /health",
            "detect": "POST /detect (multipart: file, conf, iou)",
            "annotate": "POST /annotate → PNG image with bboxes",
            "docs": "GET /docs",
        },
    }
