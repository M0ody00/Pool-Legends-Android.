extends SceneTree
func _initialize() -> void:
	call_deferred("run")
func run() -> void:
	var g = load("res://game.gd").new()
	g.testing = true
	root.add_child(g)
	var checks: int = 0
	g.game_mode = 8
	g.reset_game()
	assert(g.balls.size()==16,"8-ball rack")
	checks += 1
	g.game_mode=9
	g.reset_game()
	assert(g.balls.size()==10 and g.lowest()==1,"9-ball rack")
	checks += 1
	g.game_mode=8
	g.reset_game()
	var white = g.get_ball(0)
	var target = g.get_ball(1)
	white.p=Vector2(500,392)
	target.p=Vector2(529,392)
	white.v=Vector2(500,0)
	g.step_physics(0.001)
	assert(target.v.x>300 and white.v.x<100 and g.first_hit==1,"collision impulse")
	checks += 1
	target.p=Vector2(170,170)
	g.step_physics(0.001)
	assert(not target.live and g.sunk.has(1),"pocket capture")
	checks += 1
	g.game_mode=9
	g.reset_game()
	g.expected_hit=1
	g.first_hit=2
	assert(not g.legal_first(),"9-ball foul")
	checks += 1
	g.game_mode=8
	g.reset_game()
	g.page="game"
	g.opponent=1
	g.shoot()
	assert(g.moving and g.get_ball(0).v.length()>200,"shot starts")
	checks += 1
	for i in range(3000):
		if not g.moving: break
		g._physics_process(1.0/120.0)
	assert(not g.moving,"shot settles")
	checks += 1
	assert(g.cue_name(95)=="Aurora 08","cue catalog")
	checks += 1
	print("NATIVE_TESTS_PASSED=",checks)
	quit(0)
