from sqlalchemy import Column, Integer, String, Boolean, DateTime, ForeignKey, Float
from sqlalchemy.orm import relationship
from sqlalchemy.sql import func
from database import Base
import uuid

class User(Base):
    __tablename__ = "users"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    email = Column(String, unique=True, index=True, nullable=False)
    hashed_password = Column(String, nullable=False)
    name = Column(String, nullable=True)
    phone = Column(String, nullable=True)
    college = Column(String, nullable=True)
    course = Column(String, nullable=True)
    semester = Column(String, nullable=True)
    is_active = Column(Boolean, default=True)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    
    sessions = relationship("Session", back_populates="user")
    expenses = relationship("Expense", back_populates="user")
    budgets = relationship("Budget", back_populates="user")
    receipts = relationship("Receipt", back_populates="user")
    ai_insight = relationship("AiInsightCache", back_populates="user", uselist=False)

class Session(Base):
    __tablename__ = "sessions"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, ForeignKey("users.id"))
    token = Column(String, unique=True, index=True, nullable=False)
    expires_at = Column(DateTime(timezone=True), nullable=False)
    created_at = Column(DateTime(timezone=True), server_default=func.now())

    user = relationship("User", back_populates="sessions")

class ExpenseCategory(Base):
    __tablename__ = "expense_categories"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    name = Column(String, unique=True, index=True, nullable=False)
    icon = Column(String, nullable=True)
    is_custom = Column(Boolean, default=False)
    
    expenses = relationship("Expense", back_populates="category")

class Expense(Base):
    __tablename__ = "expenses"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, ForeignKey("users.id"))
    category_id = Column(String, ForeignKey("expense_categories.id"))
    amount = Column(Float, nullable=False)
    merchant = Column(String, nullable=True)
    date = Column(DateTime(timezone=True), default=func.now())
    payment_method = Column(String, nullable=True)
    notes = Column(String, nullable=True)
    location = Column(String, nullable=True)
    is_recurring = Column(Boolean, default=False)
    is_favorite = Column(Boolean, default=False)
    receipt_id = Column(String, ForeignKey("receipts.id"), nullable=True)
    source = Column(String, default="MANUAL")
    client_id = Column(String, unique=True, index=True, nullable=True)
    
    user = relationship("User", back_populates="expenses")
    category = relationship("ExpenseCategory", back_populates="expenses")
    receipt = relationship("Receipt", back_populates="expense")

class Receipt(Base):
    __tablename__ = "receipts"
    
    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, ForeignKey("users.id"))
    image_url = Column(String, nullable=False)
    extracted_text = Column(String, nullable=True)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    
    user = relationship("User", back_populates="receipts")
    expense = relationship("Expense", back_populates="receipt", uselist=False)

class Budget(Base):
    __tablename__ = "budgets"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, ForeignKey("users.id"))
    amount = Column(Float, nullable=False)
    period = Column(String, nullable=False) # monthly, weekly, daily
    category_id = Column(String, ForeignKey("expense_categories.id"), nullable=True)
    start_date = Column(DateTime(timezone=True), nullable=False)
    end_date = Column(DateTime(timezone=True), nullable=False)
    
    user = relationship("User", back_populates="budgets")

class AiInsightCache(Base):
    __tablename__ = "ai_insight_cache"

    id = Column(String, primary_key=True, index=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, ForeignKey("users.id"), unique=True)
    insight_text = Column(String, nullable=False)
    created_at = Column(DateTime(timezone=True), default=func.now())
    
    user = relationship("User", back_populates="ai_insight")
