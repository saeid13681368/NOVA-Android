import ast
import operator
import re

_OPERATORS = {
    ast.Add: operator.add,
    ast.Sub: operator.sub,
    ast.Mult: operator.mul,
    ast.Div: operator.truediv,
    ast.UAdd: operator.pos,
    ast.USub: operator.neg,
}

def calculate(expression):
    if not isinstance(expression, str):
        return None

    text = expression.strip().replace("×", "*").replace("÷", "/")
    if not text or len(text) > 120:
        return None

    if not re.fullmatch(r"[0-9+\-*/().\s]+", text):
        return None

    try:
        tree = ast.parse(text, mode="eval")
    except (SyntaxError, ValueError):
        return None

    def evaluate(node):
        if isinstance(node, ast.Expression):
            return evaluate(node.body)

        if isinstance(node, ast.Constant) and type(node.value) in (int, float):
            value = node.value
            if abs(value) > 10**15:
                raise ValueError("عدد خارج از محدوده")
            return value

        if isinstance(node, ast.BinOp) and type(node.op) in _OPERATORS:
            left = evaluate(node.left)
            right = evaluate(node.right)
            if isinstance(node.op, ast.Div) and right == 0:
                raise ZeroDivisionError
            result = _OPERATORS[type(node.op)](left, right)
            if abs(result) > 10**15:
                raise ValueError("نتیجه خارج از محدوده")
            return result

        if isinstance(node, ast.UnaryOp) and type(node.op) in _OPERATORS:
            return _OPERATORS[type(node.op)](evaluate(node.operand))

        raise ValueError("عبارت پشتیبانی نمی‌شود")

    try:
        result = evaluate(tree)
        if isinstance(result, float) and not result.is_integer():
            return format(result, ".12g")
        return str(int(result))
    except (ValueError, TypeError, OverflowError, ZeroDivisionError):
        return None
