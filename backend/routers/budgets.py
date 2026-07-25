from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from sqlalchemy import func
from typing import List, Dict, Any
from datetime import datetime, timedelta
import models, schemas
from database import get_db
from auth import get_current_user
import calendar

router = APIRouter(
    prefix="/budgets",
    tags=["budgets"]
)

@router.post("/", response_model=schemas.BudgetResponse)
def set_budget(
    budget: schemas.BudgetCreate,
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    # Check if a budget already exists for this period, update it if so
    existing = db.query(models.Budget).filter(
        models.Budget.user_id == current_user.id,
        models.Budget.period == budget.period
    ).first()
    
    if existing:
        existing.amount = budget.amount
        existing.start_date = budget.start_date
        existing.end_date = budget.end_date
        db.commit()
        db.refresh(existing)
        return existing
        
    db_budget = models.Budget(
        **budget.dict(exclude_unset=True),
        user_id=current_user.id
    )
    db.add(db_budget)
    db.commit()
    db.refresh(db_budget)
    return db_budget

@router.get("/progress", response_model=Dict[str, Any])
def get_budget_progress(
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    # For now, default to monthly budget progress based on the current month
    now = datetime.now()
    _, last_day = calendar.monthrange(now.year, now.month)
    start_of_month = now.replace(day=1, hour=0, minute=0, second=0, microsecond=0)
    end_of_month = now.replace(day=last_day, hour=23, minute=59, second=59, microsecond=999999)
    
    # Get active budget
    budget = db.query(models.Budget).filter(
        models.Budget.user_id == current_user.id,
        models.Budget.period == "monthly"
    ).first()
    
    budget_limit = budget.amount if budget else 0.0
    
    # Get total spent this month
    total_spent = db.query(func.sum(models.Expense.amount)).filter(
        models.Expense.user_id == current_user.id,
        models.Expense.date >= start_of_month,
        models.Expense.date <= end_of_month
    ).scalar() or 0.0
    
    return {
        "total_spent": total_spent,
        "budget_limit": budget_limit,
        "percentage": (total_spent / budget_limit * 100) if budget_limit > 0 else 0,
        "remaining": max(0.0, budget_limit - total_spent) if budget_limit > 0 else 0,
        "month": now.strftime("%B"),
        "year": now.year
    }
