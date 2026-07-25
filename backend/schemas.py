from pydantic import BaseModel, EmailStr
from typing import Optional, List
from datetime import datetime

class UserBase(BaseModel):
    email: EmailStr
    name: Optional[str] = None
    phone: Optional[str] = None
    college: Optional[str] = None
    course: Optional[str] = None
    semester: Optional[str] = None

class UserCreate(UserBase):
    password: str

class UserResponse(UserBase):
    id: str
    is_active: bool
    created_at: datetime

    class Config:
        from_attributes = True

class Token(BaseModel):
    access_token: str
    token_type: str

class TokenData(BaseModel):
    email: Optional[str] = None

class LoginRequest(BaseModel):
    email: EmailStr
    password: str

# --- Phase 4 Schemas ---

class ExpenseCategoryBase(BaseModel):
    name: str
    icon: Optional[str] = None
    is_custom: bool = False

class ExpenseCategoryResponse(ExpenseCategoryBase):
    id: str

    class Config:
        from_attributes = True

class ExpenseBase(BaseModel):
    amount: float
    merchant: Optional[str] = None
    date: Optional[datetime] = None
    category_id: str
    payment_method: Optional[str] = None
    notes: Optional[str] = None
    location: Optional[str] = None

class ExpenseCreate(ExpenseBase):
    pass

class ExpenseResponse(ExpenseBase):
    id: str
    user_id: str
    date: datetime
    category: Optional[ExpenseCategoryResponse] = None

    class Config:
        from_attributes = True

class BudgetBase(BaseModel):
    amount: float
    period: str # "monthly", "weekly"
    category_id: Optional[str] = None
    start_date: datetime
    end_date: datetime

class BudgetCreate(BudgetBase):
    pass

class BudgetResponse(BudgetBase):
    id: str
    user_id: str

    class Config:
        from_attributes = True
