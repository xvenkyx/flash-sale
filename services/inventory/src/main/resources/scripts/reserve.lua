-- Reserve units of a flash sale for one customer, ATOMICALLY.
--
-- Redis runs a script from start to finish with no other command in between, so the
-- "check stock, then take it" below can never interleave with another buyer's request.
-- That is what makes overselling impossible, even with thousands of concurrent buyers.
--
-- KEYS[1] stock key        remaining units (integer)
-- KEYS[2] limit key        max units per customer (integer)
-- KEYS[3] user key         units this customer already holds (reserved or bought)
-- KEYS[4] reservation key  hash describing this reservation
-- KEYS[5] expiries key     sorted set: reservationId -> expiry time (used to release expired holds)
-- ARGV[1] quantity, ARGV[2] userId, ARGV[3] reservationId, ARGV[4] expiresAt (epoch millis)
--
-- Returns: remaining stock (>= 0) on success, or a negative code:
--   -1 sale not loaded / not active   -2 not enough stock   -3 per-customer limit exceeded

local qty = tonumber(ARGV[1])

local stock = tonumber(redis.call('GET', KEYS[1]))
if stock == nil then
  return -1
end
if stock < qty then
  return -2
end

local limit = tonumber(redis.call('GET', KEYS[2]))
local held = tonumber(redis.call('GET', KEYS[3]) or '0')
if held + qty > limit then
  return -3
end

local remaining = redis.call('DECRBY', KEYS[1], qty)
redis.call('INCRBY', KEYS[3], qty)
redis.call('HSET', KEYS[4], 'userId', ARGV[2], 'quantity', qty, 'expiresAt', ARGV[4])
redis.call('ZADD', KEYS[5], ARGV[4], ARGV[3])
return remaining
