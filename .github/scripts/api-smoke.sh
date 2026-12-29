#!/usr/bin/env bash
# Đặt và xác nhận một đơn qua REST API. Đọc mật khẩu hai tài khoản thử từ .env.
set -euo pipefail
api="$1/api/v1"
set -a; . ./.env; set +a

call() { # call <method> <path> <token> [json]
  curl -fsS -X "$1" "$api$2" -H "Authorization: Bearer $3" -H 'Content-Type: application/json' ${4:+-d "$4"}
}
login() {
  curl -fsS "$api/auth/login" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | jq -re .accessToken
}

user=$(login user "$DEMO_USER_PASSWORD")
admin=$(login admin "$ADMIN_PASSWORD")
product=$(curl -fsS "$api/products" | jq -c '.items[] | select(.name == "Phin Đen Đá")')
item=$(jq -c '{productId: .id, sizeId: .prices[0].sizeId, quantity: 2}' <<<"$product")

call POST /cart/items "$user" "$item" | jq -e '.subtotal == 58000' >/dev/null
order=$(call POST /orders "$user" \
  '{"receiverName":"CI","receiverPhone":"0900000000","address":"Ha Noi","paymentMethod":"COD"}' | jq -re .order.id)
call PATCH "/admin/orders/$order/status" "$admin" '{"status":"ĐÃ XÁC NHẬN"}' | jq -e '.status == "ĐÃ XÁC NHẬN"' >/dev/null
call GET "/orders/$order" "$user" | jq -e '.total == 78000' >/dev/null
echo "OK: đơn $order"
