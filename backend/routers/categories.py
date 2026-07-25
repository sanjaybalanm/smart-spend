from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from typing import List
import models, schemas
from database import get_db
from auth import get_current_user

router = APIRouter(
    prefix="/categories",
    tags=["categories"]
)

@router.get("/", response_model=List[schemas.ExpenseCategoryResponse])
def get_categories(
    db: Session = Depends(get_db),
    current_user: models.User = Depends(get_current_user)
):
    categories = db.query(models.ExpenseCategory).all()
    # If the database is empty, we can auto-seed some default categories here.
    if not categories:
        default_categories = [
            models.ExpenseCategory(name="Food", icon="fastfood"),
            models.ExpenseCategory(name="Transport", icon="directions_car"),
            models.ExpenseCategory(name="Shopping", icon="shopping_bag"),
            models.ExpenseCategory(name="Entertainment", icon="movie"),
            models.ExpenseCategory(name="Bills", icon="receipt"),
            models.ExpenseCategory(name="Other", icon="category")
        ]
        db.add_all(default_categories)
        db.commit()
        categories = db.query(models.ExpenseCategory).all()
        
    return categories
