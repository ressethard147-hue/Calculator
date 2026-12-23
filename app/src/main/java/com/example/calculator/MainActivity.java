package com.example.calculator;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.math.MathContext;

public class MainActivity extends Activity {
    private TextView expressionView;
    private TextView resultView;
    private String expression = "";
    private boolean justEvaluated = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(20, 22, 29));
        getWindow().setNavigationBarColor(Color.rgb(20, 22, 29));
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(14));
        root.setBackgroundColor(Color.rgb(20, 22, 29));

        expressionView = new TextView(this);
        expressionView.setTextColor(Color.rgb(165, 171, 185));
        expressionView.setTextSize(24);
        expressionView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        expressionView.setSingleLine(true);
        root.addView(expressionView, new LinearLayout.LayoutParams(-1, 0, 1));

        resultView = new TextView(this);
        resultView.setText("0");
        resultView.setTextColor(Color.WHITE);
        resultView.setTextSize(42);
        resultView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        resultView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        resultView.setSingleLine(true);
        root.addView(resultView, new LinearLayout.LayoutParams(-1, dp(92)));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(5);
        String[][] keys = {
            {"AC", "(", ")", "÷"},
            {"7", "8", "9", "×"},
            {"4", "5", "6", "−"},
            {"1", "2", "3", "+"},
            {"±", "0", ".", "="}
        };
        for (String[] row : keys) {
            for (String key : row) {
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(22);
                b.setAllCaps(false);
                b.setTextColor(Color.WHITE);
                b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(buttonColor(key)));
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(68);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                grid.addView(b, lp);
                b.setOnClickListener(v -> onKey(key));
            }
        }
        root.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private int buttonColor(String key) {
        if (key.equals("=")) return Color.rgb(60, 130, 246);
        if (key.equals("AC") || key.equals("÷") || key.equals("×") ||
            key.equals("−") || key.equals("+") || key.equals("(") || key.equals(")"))
            return Color.rgb(65, 72, 88);
        return Color.rgb(39, 43, 54);
    }

    private void onKey(String key) {
        if (key.equals("AC")) {
            expression = "";
            justEvaluated = false;
            update("0");
            return;
        }
        if (key.equals("=")) {
            if (expression.isEmpty()) return;
            try {
                BigDecimal value = new Parser(expression).parse();
                String formatted = value.stripTrailingZeros().toPlainString();
                expressionView.setText(expression + " =");
                resultView.setText(formatted);
                expression = formatted;
                justEvaluated = true;
            } catch (RuntimeException ex) {
                resultView.setText("Error");
                justEvaluated = true;
            }
            return;
        }
        if (key.equals("±")) {
            if (expression.isEmpty()) return;
            try {
                BigDecimal value = new Parser(expression).parse().negate();
                expression = value.stripTrailingZeros().toPlainString();
                justEvaluated = false;
                update(expression);
            } catch (RuntimeException ignored) { }
            return;
        }

        if (justEvaluated) {
            if ("0123456789.".contains(key)) expression = "";
            justEvaluated = false;
        }
        String token = key;
        if (key.equals("÷")) token = "/";
        else if (key.equals("×")) token = "*";
        else if (key.equals("−")) token = "-";

        if ("+-*/".contains(token)) {
            if (expression.isEmpty()) {
                if (token.equals("-")) expression = "-";
                else return;
            } else if ("+-*/".indexOf(expression.charAt(expression.length() - 1)) >= 0) {
                expression = expression.substring(0, expression.length() - 1) + token;
            } else expression += token;
        } else if (token.equals(".")) {
            int i = expression.length() - 1;
            while (i >= 0 && (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) i--;
            if (expression.substring(i + 1).contains(".")) return;
            if (i < 0 || !Character.isDigit(expression.charAt(i + 1))) expression += "0";
            expression += ".";
        } else {
            expression += token;
        }
        update(expression.isEmpty() ? "0" : expression);
    }

    private void update(String value) {
        expressionView.setText(value);
        resultView.setText(value);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class Parser {
        private final String s;
        private int p;
        Parser(String s) { this.s = s; }

        BigDecimal parse() {
            BigDecimal value = expression();
            skip();
            if (p != s.length()) throw new IllegalArgumentException();
            return value;
        }
        private BigDecimal expression() {
            BigDecimal v = term();
            while (true) {
                skip();
                if (take('+')) v = v.add(term(), MathContext.DECIMAL64);
                else if (take('-')) v = v.subtract(term(), MathContext.DECIMAL64);
                else return v;
            }
        }
        private BigDecimal term() {
            BigDecimal v = unary();
            while (true) {
                skip();
                if (take('*')) v = v.multiply(unary(), MathContext.DECIMAL64);
                else if (take('/')) v = v.divide(unary(), MathContext.DECIMAL64);
                else return v;
            }
        }
        private BigDecimal unary() {
            skip();
            if (take('+')) return unary();
            if (take('-')) return unary().negate();
            return primary();
        }
        private BigDecimal primary() {
            skip();
            if (take('(')) {
                BigDecimal v = expression();
                skip();
                if (!take(')')) throw new IllegalArgumentException();
                return v;
            }
            int start = p;
            boolean dot = false;
            while (p < s.length()) {
                char c = s.charAt(p);
                if (Character.isDigit(c)) p++;
                else if (c == '.' && !dot) { dot = true; p++; }
                else break;
            }
            if (start == p || s.substring(start, p).equals(".")) throw new IllegalArgumentException();
            return new BigDecimal(s.substring(start, p));
        }
        private void skip() { while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++; }
        private boolean take(char c) {
            if (p < s.length() && s.charAt(p) == c) { p++; return true; }
            return false;
        }
    }
}
