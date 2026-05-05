#!/bin/bash

# G-13 Fraud Detection — Brute Force Attack Simulator
# This script sends 10 rapid POST requests to the login endpoint with incorrect passwords.
# It demonstrates the velocity/brute-force detection rule (+30 risk score) and 
# the subsequent IP block (+71 score threshold).

API_URL="http://localhost:8080/api/auth/login"
EMAIL="admin@g13.com"
# Correct password is password123, we use wrong ones here
PASSWORD="wrongpassword"

echo "=========================================================="
echo "🛡️ G-13 Sentinel: Brute Force Attack Simulation Started"
echo "Target: $API_URL"
echo "User: $EMAIL"
echo "=========================================================="
echo ""

for i in {1..10}
do
  echo "Attempt #$i:"
  
  # Send POST request and extract the HTTP status code and response body
  RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$API_URL" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"$EMAIL\", \"password\":\"$PASSWORD$i\"}")
  
  # Split the response into body and status code
  BODY=$(echo "$RESPONSE" | sed -e 's/HTTP_STATUS\:.*//g')
  STATUS=$(echo "$RESPONSE" | grep -o 'HTTP_STATUS:[0-9]*' | cut -d':' -f2)
  
  # Parse basic fields using grep/sed for simplicity (no jq required)
  STATUS_MSG=$(echo "$BODY" | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
  RISK_SCORE=$(echo "$BODY" | grep -o '"riskScore":[0-9.]*' | cut -d':' -f2)
  MESSAGE=$(echo "$BODY" | grep -o '"message":"[^"]*"' | cut -d'"' -f4)
  
  echo "  HTTP Status: $STATUS"
  echo "  Result:      $STATUS_MSG"
  echo "  Risk Score:  $RISK_SCORE"
  echo "  Message:     $MESSAGE"
  
  if [ "$STATUS_MSG" == "BLOCKED" ]; then
    echo "  🚨 IP HAS BEEN BLOCKED BY RISK ENGINE"
  fi
  
  echo ""
  
  # Small delay to ensure they don't all hit in the exact same millisecond, 
  # but fast enough to trigger the 60s velocity window
  sleep 0.5
done

echo "=========================================================="
echo "Simulation Complete."
echo "Check the database 'login_attempts' and 'blocked_ips' tables."
echo "=========================================================="
