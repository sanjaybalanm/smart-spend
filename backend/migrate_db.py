import sqlite3

try:
    conn = sqlite3.connect('smartspend.db')
    cursor = conn.cursor()
    cursor.execute("ALTER TABLE expenses ADD COLUMN source VARCHAR;")
    conn.commit()
    print("Column added successfully.")
except Exception as e:
    print(f"Error: {e}")
finally:
    conn.close()
