-- The customer paid: the reservation becomes a sale. ATOMIC.
-- Units stay taken (stock is NOT given back) and still count towards the customer's limit.
--
-- KEYS[1] reservation key, KEYS[2] expiries key
-- ARGV[1] reservationId
--
-- Returns: units confirmed (> 0), or -1 if the reservation no longer exists
--          (it expired and went back on sale, or was already confirmed).

local qty = redis.call('HGET', KEYS[1], 'quantity')
if not qty then
  return -1
end
redis.call('DEL', KEYS[1])
redis.call('ZREM', KEYS[2], ARGV[1])
return tonumber(qty)
