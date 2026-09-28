from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from sqlalchemy import extract
from typing import List, Optional
from datetime import datetime
import models, schemas
from database import get_db
from auth import get_current_user

router = APIRouter(
    prefix="/expenses",
    tags=["expenses"]
)

@router.post("/", response_model=schemas.ExpenseResponse, status_code=status.HTTP_201_CREATED)
def create_expense(
    expense: schemas.ExpenseCreate,
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    if expense.client_id:
        existing = db.query(models.Expense).filter(
            models.Expense.user_id == current_user.id,
            models.Expense.client_id == expense.client_id
        ).first()
        if existing:
            return existing

    db_expense = models.Expense(
        **expense.dict(exclude_unset=True),
        user_id=current_user.id
    )
    if db_expense.date is None:
        db_expense.date = datetime.now()
        
    db.add(db_expense)
    db.commit()
    db.refresh(db_expense)
    return db_expense

@router.get("/", response_model=List[schemas.ExpenseResponse])
def get_expenses(
    month: Optional[int] = None,
    year: Optional[int] = None,
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    query = db.query(models.Expense).filter(models.Expense.user_id == current_user.id)
    
    if month and year:
        query = query.filter(
            extract('month', models.Expense.date) == month,
            extract('year', models.Expense.date) == year
        )
        
    return query.order_by(models.Expense.date.desc()).all()

@router.delete("/{expense_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_expense(
    expense_id: str,
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    expense = db.query(models.Expense).filter(
        models.Expense.id == expense_id,
        models.Expense.user_id == current_user.id
    ).first()
    
    if not expense:
        raise HTTPException(status_code=404, detail="Expense not found")
        
    db.delete(expense)
    db.commit()
    return None
