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
    source: Optional[str] = "MANUAL"
    client_id: Optional[str] = None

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

# --- Phase 3 AI Schemas ---

class AiHealthScoreResponse(BaseModel):
    score: int
    grade: str
    why: str
    going_well: str
    improve: str
    risk_level: str
    risk_reason: str
    estimated_month_end_spending: float

class AiSpendingAnalysisResponse(BaseModel):
    summary: str
    recommendations: List[str]
    risk: str

class AiSavingRecommendation(BaseModel):
    category: str
    current_amount: float
    suggested_amount: float
    potential_saving: float

class AiSavingRecommendationsResponse(BaseModel):
    recommendations: List[AiSavingRecommendation]
    total_potential_saving: float

class AiSummaryResponse(BaseModel):
    summary: str
    top_category: str
    highest_expense: float
    budget_usage_percent: float
    recommendation: str
    potential_savings: float

class AiQueryRequest(BaseModel):
    question: str

class AiQueryResponse(BaseModel):
    answer: str

class AiInsightResponse(BaseModel):
    insight: str

class ReceiptData(BaseModel):
    merchant: str
    amount: float
    items: str

# --- Phase 4 Purchase Advisor Schemas ---

class SavingRecommendation(BaseModel):
    category: str
    amount_to_save: float

class SavingPlan(BaseModel):
    daily: float
    weekly: float
    estimated_weeks: int

class PurchaseCheckRequest(BaseModel):
    product_name: str
    price: float
    category: Optional[str] = None

class PurchaseCheckResponse(BaseModel):
    decision: str
    current_budget: float
    current_spending: float
    remaining: float
    purchase_price: float
    remaining_after_purchase: float
    projected_month_end_spending: float
    financial_health: str
    ai_explanation: str
    saving_recommendations: List[SavingRecommendation]
    saving_plan: Optional[SavingPlan] = None
