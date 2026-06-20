from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import List, Optional
from sentence_transformers import SentenceTransformer
import numpy as np

# Initialize the FastAPI app
app = FastAPI(title="Houstd AI Search")

# Load a lightweight, offline pre-trained NLP model (downloads once, runs locally)
print("Loading NLP Model...")
model = SentenceTransformer('all-MiniLM-L6-v2')
print("Model loaded successfully!")

class ApartmentInfo(BaseModel):
    id: int
    text: str
    price: float
    gender: str

class SearchRequest(BaseModel):
    query: str
    apartments: List[ApartmentInfo]
    top_k: int = 10

class SearchResponse(BaseModel):
    matched_ids: List[int]

def cosine_similarity(a, b):
    return np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b))

@app.post("/search", response_model=SearchResponse)
def search_apartments(req: SearchRequest):
    if not req.query.strip() or not req.apartments:
        return SearchResponse(matched_ids=[])

    # Generate embedding for the user's query
    query_embedding = model.encode(req.query)

    # Generate embeddings for the apartments
    texts = [apt.text for apt in req.apartments]
    apt_embeddings = model.encode(texts)

    q_lower = req.query.lower()

    # Calculate similarities with penalty/boost
    scores = []
    for i, emb in enumerate(apt_embeddings):
        apt = req.apartments[i]
        score = float(cosine_similarity(query_embedding, emb))

        # Strict Gender Filter
        if "female" in q_lower and apt.gender.lower() == "male":
            score -= 1.0 # Penalize heavily
        elif "male" in q_lower and "female" not in q_lower and apt.gender.lower() == "female":
            score -= 1.0

        # Price boost
        if "cheap" in q_lower or "affordable" in q_lower or "budget" in q_lower:
            if apt.price < 500:
                score += 0.2
            elif apt.price > 1000:
                score -= 0.3

        scores.append((apt.id, score))

    # Sort by descending score
    scores.sort(key=lambda x: x[1], reverse=True)

    # Filter out weak scores
    filtered = [apt_id for apt_id, score in scores if score > 0.15]

    # Return top K
    return SearchResponse(matched_ids=filtered[:req.top_k])

# Run with: uvicorn main:app --reload --port 5000
