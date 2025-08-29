package com.deepak.bfhl;

/**
 * SQL builders for the BFHL assignment.
 */
public class SqlFactory {

    /**
     * Question 1 (MySQL/MariaDB version):
     * Find the highest salary paid NOT on the 1st day of any month,
     * and return salary, full name, age, and department.
     *
     * Columns required: SALARY, NAME, AGE, DEPARTMENT_NAME
     *
     * Based on the provided schema and problem statement. 
     */
    public static String q1MySql() {
        return """
            SELECT
                p.AMOUNT AS SALARY,
                CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,
                TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
                d.DEPARTMENT_NAME
            FROM PAYMENTS p
            JOIN EMPLOYEE e   ON e.EMP_ID = p.EMP_ID
            JOIN DEPARTMENT d ON d.DEPARTMENT_ID = e.DEPARTMENT
            JOIN (
                SELECT MAX(AMOUNT) AS max_amt
                FROM PAYMENTS
                WHERE DAY(PAYMENT_TIME) <> 1
            ) mx ON p.AMOUNT = mx.max_amt
            WHERE DAY(p.PAYMENT_TIME) <> 1
            """;
    }

    /**
     * (Optional) PostgreSQL flavor – use this if the evaluator expects Postgres.
     * Keep one dialect in the final submission; default is MySQL above.
     */
    public static String q1Postgres() {
        return """
            SELECT
                p.amount AS salary,
                (e.first_name || ' ' || e.last_name) AS name,
                DATE_PART('year', AGE(CURRENT_DATE, e.dob))::int AS age,
                d.department_name
            FROM payments p
            JOIN employee e   ON e.emp_id = p.emp_id
            JOIN department d ON d.department_id = e.department
            JOIN (
                SELECT MAX(amount) AS max_amt
                FROM payments
                WHERE EXTRACT(DAY FROM payment_time) <> 1
            ) mx ON p.amount = mx.max_amt
            WHERE EXTRACT(DAY FROM p.payment_time) <> 1
            """;
    }
}
