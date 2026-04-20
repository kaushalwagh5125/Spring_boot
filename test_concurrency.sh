#!/bin/bash
# test_concurrency.sh
# Simulates 200 concurrent bot replies to a post (ID 1)
# Requirement: Exactly 100 should succeed, others should fail with 429.

echo "Creating a human post first..."
curl -X POST http://localhost:8080/api/posts \
  -H "Content-Type: application/json" \
  -d '{"authorId": 1, "authorType": "USER", "content": "The Target Post"}'

echo -e "\nStarting 200 concurrent bot replies..."
for i in {1..200}
do
   # Note: & runs it in background for concurrency
   curl -s -w "%{http_code}\n" -o /dev/null -X POST http://localhost:8080/api/posts/1/comments \
     -H "Content-Type: application/json" \
     -d "{\"authorId\": 1, \"authorType\": \"BOT\", \"content\": \"Bot reply $i\"}" &
done

wait
echo "Done. Check DB count and Redis bot_count for post 1."
