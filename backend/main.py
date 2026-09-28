from dotenv import load_dotenv
load_dotenv()

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
import os
import models
from database import engine
from routers import users, expenses, budgets, categories, ai

models.Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="SmartSpend API",
    description="Backend API for SmartSpend - AI Powered Student Expense Tracker",
    version="1.0.0"
)

# Configure CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(users.router)
app.include_router(categories.router)
app.include_router(expenses.router)
app.include_router(budgets.router)
app.include_router(ai.router)

@app.get("/")
def read_root():
    return {"message": "Welcome to SmartSpend API"}

@app.get("/health")
def health_check():
    return {"status": "ok"}
