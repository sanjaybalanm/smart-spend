from fastapi import APIRouter, HTTPException, Depends
import os
import google.generativeai as genai
import json
from sqlalchemy.orm import Session
from datetime import datetime, timedelta

from database import get_db
from models import User, AiInsightCache
import schemas
from services.financial_context import get_financial_context

router = APIRouter(
    prefix="/ai",
    tags=["AI"]
)

# Temp dummy user for Android testing since token interceptor isn't implemented
def get_dummy_user(db: Session = Depends(get_db)):
    user = db.query(User).first()
    if not user:
        user = User(email="test@example.com", hashed_password="123")
        db.add(user)
        db.commit()
        db.refresh(user)
    return user

# GEMINI_API_KEY must be in environment
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
if GEMINI_API_KEY:
    genai.configure(api_key=GEMINI_API_KEY)
model = genai.GenerativeModel('gemini-flash-latest')

def get_gemini_json_response(prompt: str) -> dict:
    if not GEMINI_API_KEY:
        raise HTTPException(status_code=503, detail="Gemini API Key not configured.")
    try:
        response = model.generate_content(prompt)
        text = response.text.strip().removeprefix("```json").removeprefix("```").removesuffix("```").strip()
        return json.loads(text)
    except Exception as e:
        print(f"Gemini Error: {e}")
        raise HTTPException(status_code=500, detail="Failed to communicate with AI.")

# Existing categorize endpoint
@router.post("/categorize")
def categorize_receipt(data: schemas.ReceiptData, current_user: User = Depends(get_dummy_user)):
    prompt = f"""
    You are an AI for an expense tracker app. Categorize this receipt into one of these categories: 
    Food, Transport, Shopping, Education, Medical, Entertainment, Hostel, Rent, Recharge, Utilities, Groceries, Stationery, Travel, Others.

    Merchant: {data.merchant}
    Amount: {data.amount}
    Items: {data.items}

    Return ONLY a valid JSON object in this format (no markdown tags, no markdown code blocks):
    {{
        "category": "Food",
        "confidence": 0.95,
        "reason": "Merchant is a known restaurant."
    }}
    """
    try:
        return get_gemini_json_response(prompt)
    except:
        return {"category": "Others", "confidence": 0.0, "reason": "Failed to predict."}

def calculate_health_and_risk(context: dict):
    budget = context["monthly_budget"]
    spent = context["total_spent"]
    days_rem = context["days_remaining"]
    now = datetime.now()
    _, last_day = __import__('calendar').monthrange(now.year, now.month)
    
    if budget <= 0:
        return 0, "No Budget", "HIGH", "No budget set."

    pct_used = (spent / budget) * 100
    days_passed = last_day - days_rem
    expected_pct = (days_passed / last_day) * 100 if last_day > 0 else 100
    
    # Base score on adherence to expected run rate
    score = 100 - max(0, pct_used - expected_pct) * 2
    score = min(max(int(score), 0), 100)
    
    if score >= 80: grade = "Excellent"
    elif score >= 60: grade = "Good"
    elif score >= 40: grade = "Fair"
    else: grade = "Poor"

    # Risk level
    if pct_used > 100: risk_level, risk_reason = "CRITICAL", "Budget exceeded."
    elif pct_used > 90 and days_rem > 3: risk_level, risk_reason = "HIGH", "Almost out of budget."
    elif pct_used > expected_pct + 10: risk_level, risk_reason = "MODERATE", "Spending slightly faster than expected."
    else: risk_level, risk_reason = "LOW", "Spending is on track."
    
    return score, grade, risk_level, risk_reason

@router.get("/health", response_model=schemas.AiHealthScoreResponse)
def get_health_score(current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    score, grade, risk_level, risk_reason = calculate_health_and_risk(context)
    
    now = datetime.now()
    _, last_day = __import__('calendar').monthrange(now.year, now.month)
    days_passed = last_day - context["days_remaining"]
    avg_daily = context["total_spent"] / days_passed if days_passed > 0 else 0
    estimated = context["total_spent"] + (avg_daily * context["days_remaining"])
    
    prompt = f"""
    You are a financial consultant. 
    Context:
    Score: {score}/100 ({grade})
    Risk: {risk_level}
    Budget: {context['monthly_budget']}
    Spent: {context['total_spent']}
    
    Explain this score. Return ONLY JSON:
    {{
        "why": "Brief explanation of the score.",
        "going_well": "One thing they are doing well.",
        "improve": "One thing to improve."
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    
    return schemas.AiHealthScoreResponse(
        score=score,
        grade=grade,
        why=ai_resp.get("why", ""),
        going_well=ai_resp.get("going_well", ""),
        improve=ai_resp.get("improve", ""),
        risk_level=risk_level,
        risk_reason=risk_reason,
        estimated_month_end_spending=round(estimated, 2)
    )

@router.get("/spending-analysis", response_model=schemas.AiSpendingAnalysisResponse)
def get_spending_analysis(current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    _, _, risk_level, _ = calculate_health_and_risk(context)
    
    prompt = f"""
    You are a financial consultant for students. Use this real data to analyze spending:
    {context['context_str']}
    
    DO NOT invent data. Provide practical, student-friendly recommendations.
    Return ONLY JSON:
    {{
        "summary": "Short 2 sentence analysis of their biggest spending area and trend.",
        "recommendations": ["Tip 1", "Tip 2", "Tip 3"]
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    
    return schemas.AiSpendingAnalysisResponse(
        summary=ai_resp.get("summary", ""),
        recommendations=ai_resp.get("recommendations", []),
        risk=risk_level
    )

@router.get("/saving-recommendations", response_model=schemas.AiSavingRecommendationsResponse)
def get_saving_recommendations(current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    
    prompt = f"""
    Identify realistic saving opportunities based on this spending:
    {context['context_str']}
    
    Only suggest reductions for discretionary categories (like Food, Entertainment, Shopping).
    Return ONLY JSON:
    {{
        "recommendations": [
            {{
                "category": "Food",
                "current_amount": 4200,
                "suggested_amount": 3300,
                "potential_saving": 900
            }}
        ],
        "total_potential_saving": 900
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    return schemas.AiSavingRecommendationsResponse(**ai_resp)

@router.post("/query", response_model=schemas.AiQueryResponse)
def natural_language_query(request: schemas.AiQueryRequest, current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    
    prompt = f"""
    You are SmartSpend AI. Answer the user's question accurately using ONLY this financial data:
    {context['context_str']}
    
    User Question: {request.question}
    
    Be direct, concise, and do not invent data. If the answer cannot be determined from the data, say so.
    Return ONLY JSON:
    {{
        "answer": "Your direct answer here."
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    return schemas.AiQueryResponse(answer=ai_resp.get("answer", ""))

@router.get("/daily-insight", response_model=schemas.AiInsightResponse)
def get_daily_insight(current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    # Check cache first
    today = datetime.now().date()
    cache = db.query(AiInsightCache).filter(AiInsightCache.user_id == current_user.id).first()
    
    if cache and cache.created_at.date() == today:
        return schemas.AiInsightResponse(insight=cache.insight_text)
        
    context = get_financial_context(db, current_user.id)
    
    # If no data, return default
    if context["total_spent"] == 0:
        return schemas.AiInsightResponse(insight="Add a few expenses to unlock personalized AI insights.")
        
    prompt = f"""
    Create a single, concise (1 sentence) and friendly financial insight/tip based on this data:
    {context['context_str']}
    Example: "✨ You are spending 18% more on food this week than last week."
    Return ONLY JSON:
    {{
        "insight": "Your insight here starting with an emoji."
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    insight_text = ai_resp.get("insight", "Track your spending carefully to save more.")
    
    if cache:
        cache.insight_text = insight_text
        cache.created_at = datetime.now()
    else:
        new_cache = AiInsightCache(user_id=current_user.id, insight_text=insight_text)
        db.add(new_cache)
    db.commit()
    
    return schemas.AiInsightResponse(insight=insight_text)

@router.get("/summary/{period}", response_model=schemas.AiSummaryResponse)
def get_summary(period: str, current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    
    if context["total_spent"] == 0:
        return schemas.AiSummaryResponse(
            summary="Not enough spending data yet.",
            top_category="N/A",
            highest_expense=0.0,
            budget_usage_percent=0.0,
            recommendation="Add a few expenses to unlock personalized AI insights.",
            potential_savings=0.0
        )

    prompt = f"""
    Create a {period} summary based on this data:
    {context['context_str']}
    
    Return ONLY JSON:
    {{
        "summary": "Short 2 sentence summary.",
        "top_category": "Food",
        "highest_expense": 420,
        "budget_usage_percent": 82.5,
        "recommendation": "Short tip.",
        "potential_savings": 50.0
    }}
    """
    
    ai_resp = get_gemini_json_response(prompt)
    return schemas.AiSummaryResponse(**ai_resp)

@router.post("/purchase-advisor", response_model=schemas.PurchaseCheckResponse)
def purchase_advisor(request: schemas.PurchaseCheckRequest, current_user: User = Depends(get_dummy_user), db: Session = Depends(get_db)):
    context = get_financial_context(db, current_user.id)
    budget = context["monthly_budget"]
    spent = context["total_spent"]
    remaining = budget - spent
    price = request.price
    
    # Financial Health Calculation
    score, grade, risk_level, _ = calculate_health_and_risk(context)
    
    # Projected spending calculation
    now = datetime.now()
    _, last_day = __import__('calendar').monthrange(now.year, now.month)
    days_passed = last_day - context["days_remaining"]
    avg_daily = spent / days_passed if days_passed > 0 else 0
    estimated_month_end = spent + (avg_daily * context["days_remaining"])
    projected_after_purchase = estimated_month_end + price
    remaining_after = remaining - price

    # Deterministic Decision Logic
    if budget <= 0:
        decision = "NOT_RECOMMENDED"
    elif price > remaining:
        decision = "NOT_RECOMMENDED"
    elif projected_after_purchase > budget:
        decision = "WAIT"
    else:
        decision = "SAFE_TO_BUY"

    # Call Gemini for explanation and savings plan
    prompt = f"""
    You are a financial advisor for a student. The student wants to buy '{request.product_name}' for ₹{price}.
    Based on deterministic calculations, the decision is: {decision}.
    
    Financial Context:
    - Monthly Budget: ₹{budget}
    - Current Spending: ₹{spent}
    - Remaining Budget (Before): ₹{remaining}
    - Remaining Budget (After): ₹{remaining_after}
    - Projected Month-End Spending (After): ₹{projected_after_purchase}
    - Current Financial Health: {score}/100 ({grade})
    
    DO NOT invent financial numbers or override the '{decision}' decision.
    Explain the decision clearly in 2-3 sentences.
    If the decision is WAIT or NOT_RECOMMENDED, provide 1-3 practical savings recommendations (categories to cut back) based on this real spending:
    {context['context_str']}
    Also, if it's WAIT or NOT_RECOMMENDED, generate a saving plan to afford the item (daily/weekly amounts and estimated weeks). If it's SAFE_TO_BUY, leave recommendations empty and plan as null.
    
    Return ONLY JSON matching this format:
    {{
        "ai_explanation": "Your explanation here.",
        "saving_recommendations": [
            {{"category": "Food", "amount_to_save": 500}}
        ],
        "saving_plan": {{"daily": 100, "weekly": 700, "estimated_weeks": 5}} 
    }}
    """
    
    try:
        ai_resp = get_gemini_json_response(prompt)
    except:
        ai_resp = {{
            "ai_explanation": "AI explanation unavailable at this moment.",
            "saving_recommendations": [],
            "saving_plan": None
        }}
    
    # Extract optional fields properly
    saving_plan_data = ai_resp.get("saving_plan")
    saving_plan = schemas.SavingPlan(**saving_plan_data) if saving_plan_data and isinstance(saving_plan_data, dict) and "daily" in saving_plan_data else None
    
    recommendations = [schemas.SavingRecommendation(**r) for r in ai_resp.get("saving_recommendations", [])]
    
    return schemas.PurchaseCheckResponse(
        decision=decision,
        current_budget=budget,
        current_spending=spent,
        remaining=remaining,
        purchase_price=price,
        remaining_after_purchase=remaining_after,
        projected_month_end_spending=projected_after_purchase,
        financial_health=f"{score}/100 ({grade})",
        ai_explanation=ai_resp.get("ai_explanation", "Analysis completed."),
        saving_recommendations=recommendations,
        saving_plan=saving_plan
    )

