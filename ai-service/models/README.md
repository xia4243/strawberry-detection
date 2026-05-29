# models/

把毕设训练好的模型文件放在这里：

```
models/
└── best.pt    ← 把这个文件放进来
```

## 来源

毕设里的最优权重通常在：
```
D:\Z\strawberry detection YOLO\runs\detect\v8_gen2_v3\weights\best.pt
```

复制到本目录即可：

```bash
cp "D:/Z/strawberry detection YOLO/runs/detect/v8_gen2_v3/weights/best.pt" "D:/Project/ai-service/models/best.pt"
```

## 备用

如果还没有训练好的模型，临时可以用 Ultralytics 预训练权重测试整个 pipeline：

```bash
# 在 ai-service/models/ 目录下
wget https://github.com/ultralytics/assets/releases/download/v8.3.0/yolov8n.pt -O best.pt
```

注意：用 yolov8n.pt 检测的是 COCO 80 类（人、车、猫等），不是草莓。仅用于验证服务能跑通。

## 类别名

如果你毕设的 4 阶段类别顺序不是 `[MS, FDS, FS, TS]`，改 `app/yolo_runner.py` 里的：

```python
DEFAULT_CLASS_NAMES = ["MS", "FDS", "FS", "TS"]
CLASS_NAMES_JP = {
    "MS": "成熟期 (Mature Stage)",
    "FDS": "完全成熟期 (Fully Developed)",
    ...
}
```

实际上 best.pt 里通常自带 names 信息，会自动用，**这里只是 fallback**。
