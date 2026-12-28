-- Give a reservation's units back to the sale (customer cancelled, or the hold expired). ATOMIC.
--
-- KEYS[1] stock key, KEYS[2] user key, KEYS[3] reservation key, KEYS[4] expiries key
-- ARGV[1] reservationId, ARGV[2] expected userId ('' = any, used by the expiry job)
--
-- Returns: units released (> 0), or -1 reservation not found (already confirmed/released),
--          -2 reservation belongs to someone else.
-- Safe to run twice or from two app instances at once: the second run finds nothing (-1).

local qty = redis.call('HGET', KEYS[3], 'quantity')
if not qty then
  return -1
end
if ARGV[2] ~= '' and redis.call('HGET', KEYS[3], 'userId') ~= ARGV[2] then
  return -2
end
redis.call('INCRBY', KEYS[1], qty)
redis.call('DECRBY', KEYS[2], qty)
redis.call('DEL', KEYS[3])
redis.call('ZREM', KEYS[4], ARGV[1])
return tonumber(qty)
