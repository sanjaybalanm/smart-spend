from sqlalchemy.orm import Session
from sqlalchemy import func
from datetime import datetime, timedelta
import calendar
from models import Expense, Budget, ExpenseCategory

def get_financial_context(db: Session, user_id: str):
    now = datetime.now()
    _, last_day = calendar.monthrange(now.year, now.month)
    first_day_of_month = datetime(now.year, now.month, 1)
    
    # Calculate Days Remaining
    days_remaining = last_day - now.day

    # Monthly Budget
    budget_record = db.query(Budget).filter(
        Budget.user_id == user_id,
        Budget.period == "monthly"
    ).first()
    monthly_budget = budget_record.amount if budget_record else 0.0

    # Total Spent this month
    expenses_this_month = db.query(Expense).filter(
        Expense.user_id == user_id,
        Expense.date >= first_day_of_month
    ).all()

    total_spent = sum(exp.amount for exp in expenses_this_month)
    remaining = max(0.0, monthly_budget - total_spent)
    
    # Category Spending
    category_spending = {}
    for exp in expenses_this_month:
        cat_name = exp.category.name if exp.category else "Uncategorized"
        category_spending[cat_name] = category_spending.get(cat_name, 0.0) + exp.amount

    # Recent Expenses (Last 10)
    recent_expenses = db.query(Expense).filter(Expense.user_id == user_id)\
        .order_by(Expense.date.desc()).limit(10).all()
    
    recent_formatted = [
        {"merchant": exp.merchant, "amount": exp.amount, "category": exp.category.name if exp.category else "Uncategorized", "date": exp.date.strftime("%Y-%m-%d")}
        for exp in recent_expenses
    ]

    # Calculate weekly trend (This week vs Last week)
    today = now.date()
    start_of_this_week = datetime.combine(today - timedelta(days=today.weekday()), datetime.min.time())
    start_of_last_week = start_of_this_week - timedelta(days=7)
    
    spent_this_week = sum(exp.amount for exp in db.query(Expense).filter(
        Expense.user_id == user_id,
        Expense.date >= start_of_this_week
    ).all())
    
    spent_last_week = sum(exp.amount for exp in db.query(Expense).filter(
        Expense.user_id == user_id,
        Expense.date >= start_of_last_week,
        Expense.date < start_of_this_week
    ).all())

    # Build Context String
    context_str = f"Current Month: {now.strftime('%B %Y')}\n"
    context_str += f"Monthly Budget: {monthly_budget}\n"
    context_str += f"Total Spent: {total_spent}\n"
    context_str += f"Remaining: {remaining}\n"
    context_str += f"Days Remaining: {days_remaining}\n\n"
    
    context_str += "Category Spending:\n"
    for cat, amt in category_spending.items():
        context_str += f"- {cat}: {amt}\n"
    
    context_str += f"\nSpending Trend: Spent {spent_this_week} this week vs {spent_last_week} last week.\n"
    
    context_str += "\nRecent Expenses:\n"
    for r in recent_formatted:
        context_str += f"- {r['merchant']} ({r['category']}): {r['amount']} on {r['date']}\n"

    return {
        "monthly_budget": monthly_budget,
        "total_spent": total_spent,
        "remaining": remaining,
        "days_remaining": days_remaining,
        "category_spending": category_spending,
        "recent_expenses": recent_formatted,
        "spent_this_week": spent_this_week,
        "spent_last_week": spent_last_week,
        "context_str": context_str
    }
