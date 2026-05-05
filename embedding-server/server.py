"""
Embedding Server
使用 BGE 模型提供文本向量化服务
"""

from flask import Flask, request, jsonify
from sentence_transformers import SentenceTransformer
import os

app = Flask(__name__)

# 加载模型
MODEL_PATH = r"D:\Project\zhongyao1\models\bge-small-zh-v1.5"

print(f"Loading model from: {MODEL_PATH}")
if os.path.exists(MODEL_PATH) and os.listdir(MODEL_PATH):
    model = SentenceTransformer(MODEL_PATH)
else:
    print("Model not found locally, downloading from HuggingFace...")
    model = SentenceTransformer("BAAI/bge-small-zh-v1.5")
    # 保存到本地
    model.save(MODEL_PATH)
    print(f"Model saved to: {MODEL_PATH}")

print("Model loaded successfully!")


@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok"})


@app.route("/embed", methods=["POST"])
def embed():
    """生成文本向量"""
    data = request.json
    texts = data.get("input", [])

    if not texts:
        return jsonify({"error": "No input provided"}), 400

    # 生成向量
    embeddings = model.encode(texts, normalize_embeddings=True)

    # 转换为列表
    result = []
    for emb in embeddings:
        result.append(emb.tolist())

    return jsonify({
        "data": [
            {"embedding": emb, "index": i}
            for i, emb in enumerate(result)
        ]
    })


@app.route("/embed/batch", methods=["POST"])
def embed_batch():
    """批量生成向量"""
    data = request.json
    texts = data.get("input", [])

    if not texts:
        return jsonify({"error": "No input provided"}), 400

    # 批量生成向量
    embeddings = model.encode(texts, normalize_embeddings=True, batch_size=32)

    # 转换为列表
    result = []
    for emb in embeddings:
        result.append(emb.tolist())

    return jsonify({
        "data": [
            {"embedding": emb, "index": i}
            for i, emb in enumerate(result)
        ]
    })


if __name__ == "__main__":
    print("Starting Embedding Server on port 5001...")
    app.run(host="0.0.0.0", port=5001, debug=False)
