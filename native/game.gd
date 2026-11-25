extends Node2D

class Ball:
	var id: int
	var p: Vector2
	var v: Vector2 = Vector2.ZERO
	var live: bool = true
	func _init(n: int, pos: Vector2):
		id = n
		p = pos

const R: float = 15.0
const L: float = 170.0
const T: float = 170.0
const W: float = 940.0
const H: float = 444.0
const STOP: float = 7.0
const POCKETS = [Vector2(170,170),Vector2(640,161),Vector2(1110,170),Vector2(170,614),Vector2(640,623),Vector2(1110,614)]
const BALL_COLORS = ["#f5efe3","#e7b522","#2455bd","#b72c2e","#713b9c","#e77c23","#247e46","#852a40","#181c22"]
const VENUES = ["Emerald Club","Royal Walnut","Ocean Lounge","Crimson Room","Midnight Hall","Sapphire Club","Copper House","Jade Palace","Ivory Salon","Violet Room","Desert Gold","Atlantic Hall","Onyx Club","Grand Arena"]
const FELTS = ["#176b47","#205d42","#215e76","#802f3b","#273a4b","#254f9c","#87503a","#207760","#827b57","#554078","#92743a","#175c65","#283c39","#246e4e"]
const WOODS = ["#774626","#925737","#573b2d","#472b30","#343439","#4b3024","#8f4e2e","#533f2b","#9a7748","#493344","#87633b","#352c2d","#242628","#6b4528"]
const FAMILIES = ["Maple","Walnut","Ebony","Carbon","Jade","Ruby","Sapphire","Ivory","Copper","Royal","Onyx","Aurora"]
const CUE_COLORS = ["#b07843","#6e4130","#24262b","#394a54","#32966c","#ad353e","#305eb6","#e6d6b6","#c48550","#9b71bf","#343639","#5faca9"]

var balls: Array[Ball] = []
var game_mode: int = 8
var opponent: int = 0
var difficulty: int = 1
var turn: int = 0
var groups: Array[int] = [0,0]
var venue: int = 0
var cue: int = 0
var page: String = "home"
var cue_page: int = 0
var aim: Vector2 = Vector2.RIGHT
var power: float = 0.64
var spin: Vector2 = Vector2.ZERO
var active: bool = false
var moving: bool = false
var ball_in_hand: bool = false
var first_hit: int = -1
var expected_hit: int = 1
var sunk: Array[int] = []
var rail_after: bool = false
var break_shot: bool = true
var cpu_delay: float = 0.0
var notice: String = "Choose a match"
var winner: int = -1
var wins: int = 0
var music_on: bool = true
var sound_on: bool = true
var effects: AudioStreamPlayer
var music: AudioStreamPlayer
var hit_stream: AudioStreamWAV
var pocket_stream: AudioStreamWAV
var last_sound: float = 0.0
var drag_power: bool = false
var touch_id: int = -1
var buttons: Array[Dictionary] = []
var rng: RandomNumberGenerator = RandomNumberGenerator.new()
var testing: bool = false

func _ready() -> void:
	rng.randomize()
	read_save()
	if not DisplayServer.get_name() == "headless":
		setup_audio()
	reset_game()
	page = "home"
	queue_redraw()

func read_save() -> void:
	var f = ConfigFile.new()
	if f.load("user://settings.cfg") == OK:
		venue = clampi(int(f.get_value("options","venue",0)),0,13)
		cue = clampi(int(f.get_value("options","cue",0)),0,95)
		wins = maxi(0,int(f.get_value("stats","wins",0)))
		music_on = bool(f.get_value("options","music",true))
		sound_on = bool(f.get_value("options","sound",true))

func save_settings() -> void:
	if testing:
		return
	var f = ConfigFile.new()
	f.set_value("options","venue",venue)
	f.set_value("options","cue",cue)
	f.set_value("options","music",music_on)
	f.set_value("options","sound",sound_on)
	f.set_value("stats","wins",wins)
	f.save("user://settings.cfg")

func reset_game() -> void:
	balls.clear()
	balls.append(Ball.new(0,Vector2(405,392)))
	var rack: Array[int] = [1,10,3,12,8,5,6,14,2,9,15,4,11,7,13]
	if game_mode == 9:
		rack.assign([1,2,3,4,9,5,6,7,8])
	var idx: int = 0
	var rows: Array[int] = [1,2,3,4,5]
	if game_mode == 9:
		rows.assign([1,2,3,2,1])
	for col in range(rows.size()):
		for row in range(rows[col]):
			var pos = Vector2(810.0 + float(col) * 27.2,392.0 + (float(row)-(float(rows[col])-1.0)*0.5)*31.0)
			balls.append(Ball.new(rack[idx],pos))
			idx += 1
	turn = 0
	groups.assign([0,0])
	aim = Vector2.RIGHT
	power = 0.64
	spin = Vector2.ZERO
	moving = false
	ball_in_hand = false
	break_shot = true
	spin_panel = false
	first_hit = -1
	sunk.clear()
	winner = -1
	active = true
	cpu_delay = 0.0
	notice = "Break shot - drag on the cloth to aim"

func get_ball(n: int) -> Ball:
	for b in balls:
		if b.id == n:
			return b
	return null

func lowest() -> int:
	for n in range(1,16):
		var b = get_ball(n)
		if b != null and b.live:
			return n
	return 0

func group_of(n: int) -> int:
	if n >= 1 and n <= 7: return 1
	if n >= 9 and n <= 15: return 2
	return 0

func remaining(g: int) -> int:
	var count: int = 0
	for b in balls:
		if b.live and group_of(b.id) == g:
			count += 1
	return count

func is_cpu() -> bool:
	return opponent == 0 and turn == 1

func shoot() -> void:
	if moving or not active or winner >= 0 or ball_in_hand:
		return
	var white = get_ball(0)
	if white == null or not white.live:
		return
	expected_hit = lowest()
	first_hit = -1
	sunk.clear()
	rail_after = false
	white.v = aim.normalized() * (160.0 + power * 1550.0)
	moving = true
	notice = "Shot in play"
	play_effect(hit_stream,-7.0)

func _physics_process(delta: float) -> void:
	if page != "game" or not active:
		return
	last_sound = maxf(0.0,last_sound-delta)
	if moving:
		for sub in range(2):
			step_physics(delta * 0.5)
		var has_motion = false
		for b in balls:
			if b.live and b.v.length_squared() > STOP*STOP:
				has_motion = true
				break
		if not has_motion:
			for b in balls: b.v = Vector2.ZERO
			moving = false
			finish_shot()
	elif is_cpu() and winner < 0:
		cpu_delay += delta
		if cpu_delay > 0.85:
			cpu_delay = 0.0
			cpu_shoot()
	queue_redraw()

func step_physics(dt: float) -> void:
	for b in balls:
		if not b.live: continue
		b.p += b.v * dt
		b.v = b.v.move_toward(Vector2.ZERO,95.0*dt)
		b.v *= pow(0.965,dt*60.0)
		for p in POCKETS:
			if b.p.distance_to(p) < 26.5:
				b.live = false
				b.v = Vector2.ZERO
				sunk.append(b.id)
				play_effect(pocket_stream,-12.0)
				break
		if not b.live: continue
		var rail: bool = false
		if b.p.x < L+R:
			b.p.x = L+R
			b.v.x = absf(b.v.x)*0.83
			rail = true
		elif b.p.x > L+W-R:
			b.p.x = L+W-R
			b.v.x = -absf(b.v.x)*0.83
			rail = true
		if b.p.y < T+R:
			b.p.y = T+R
			b.v.y = absf(b.v.y)*0.83
			rail = true
		elif b.p.y > T+H-R:
			b.p.y = T+H-R
			b.v.y = -absf(b.v.y)*0.83
			rail = true
		if rail:
			if first_hit >= 0: rail_after = true
			if b.id == 0:
				b.v += b.v.orthogonal().normalized()*spin.x*minf(65.0,b.v.length()*0.10)
				spin.x *= 0.55
	for i in range(balls.size()):
		var a = balls[i]
		if not a.live: continue
		for j in range(i+1,balls.size()):
			var b = balls[j]
			if not b.live: continue
			var diff: Vector2 = b.p-a.p
			var dist: float = diff.length()
			if dist >= R*2.0: continue
			var n: Vector2 = diff/dist if dist > 0.001 else Vector2.RIGHT
			var overlap: float = (2.0*R-dist)*0.5
			a.p -= n*overlap
			b.p += n*overlap
			var closing: float = (a.v-b.v).dot(n)
			if closing <= 0.0: continue
			var impulse: Vector2 = n*closing*0.97
			a.v -= impulse
			b.v += impulse
			if a.id == 0 and first_hit < 0:
				first_hit = b.id
				a.v += n*spin.y*closing*0.24
				spin.y = 0.0
			elif b.id == 0 and first_hit < 0:
				first_hit = a.id
				b.v -= n*spin.y*closing*0.24
				spin.y = 0.0
			if closing > 75.0 and last_sound <= 0.0:
				play_effect(hit_stream,clampf(-25.0+closing/60.0,-25.0,-4.0))
				last_sound = 0.055

func legal_first() -> bool:
	if first_hit <= 0: return false
	if game_mode == 9: return first_hit == expected_hit
	if groups[turn] == 0: return first_hit != 8 or break_shot
	if remaining(groups[turn]) == 0 and first_hit == 8: return true
	return group_of(first_hit) == groups[turn]

func finish_shot() -> void:
	var foul: bool = sunk.has(0) or not legal_first() or (sunk.is_empty() and not rail_after)
	if opponent == 2:
		if sunk.has(0): place_white_default()
		if lowest() == 0: reset_game()
		notice = "Practice - aim and shoot"
		return
	if game_mode == 8 and sunk.has(8):
		if break_shot:
			var eight = get_ball(8)
			eight.p = free_spot(Vector2(810,392))
			eight.live = true
		else:
			if groups[turn] != 0 and remaining(groups[turn]) == 0 and not foul:
				end_match(turn)
			else:
				end_match(1-turn)
			return
	if game_mode == 9 and sunk.has(9):
		if foul:
			var nine = get_ball(9)
			nine.p = free_spot(Vector2(810,392))
			nine.live = true
		else:
			end_match(turn)
			return
	var own: bool = false
	for n in sunk:
		if n <= 0 or (game_mode == 8 and n == 8): continue
		if game_mode == 9: own = true
		elif not foul and not break_shot:
			if groups[turn] == 0:
				groups[turn] = group_of(n)
				groups[1-turn] = 3-groups[turn]
			if group_of(n) == groups[turn]: own = true
		elif break_shot: own = true
	break_shot = false
	if foul or not own: turn = 1-turn
	if foul:
		ball_in_hand = true
		get_ball(0).live = false
		notice = "Foul - tap a free spot for the cue ball"
	else: notice = "Your shot" if not is_cpu() else "Opponent is aiming"
	cpu_delay = 0.0

func end_match(player: int) -> void:
	winner = player
	active = false
	if player == 0:
		wins += 1
		save_settings()
	notice = "Ahmed wins!" if player == 0 else "Opponent wins"

func clear_position(p: Vector2) -> bool:
	if p.x < L+R or p.x > L+W-R or p.y < T+R or p.y > T+H-R:
		return false
	for q in POCKETS:
		if p.distance_to(q)<39.0: return false
	for b in balls:
		if b.id != 0 and b.live and p.distance_to(b.p)<R*2.0+1.0: return false
	return true

func free_spot(start: Vector2) -> Vector2:
	for k in range(25):
		var p: Vector2 = start + Vector2(-float(k)*32.0,0)
		if clear_position(p): return p
	return Vector2(300,392)

func place_white_default() -> void:
	var b = get_ball(0)
	b.p = free_spot(Vector2(405,392))
	b.v = Vector2.ZERO
	b.live = true
	ball_in_hand = false

func cpu_shoot() -> void:
	if ball_in_hand: place_white_default()
	var white = get_ball(0)
	var chosen: Vector2 = Vector2.RIGHT
	var best: float = INF
	for b in balls:
		if b.id == 0 or not b.live: continue
		if game_mode == 9 and b.id != lowest(): continue
		if game_mode == 8:
			if groups[turn] == 0 and b.id == 8: continue
			if groups[turn] != 0 and b.id != 8 and group_of(b.id) != groups[turn]: continue
			if b.id == 8 and remaining(groups[turn]) > 0: continue
		for p in POCKETS:
			var ghost: Vector2 = b.p-(p-b.p).normalized()*2.0*R
			var d: Vector2 = ghost-white.p
			if d.length()<R: continue
			var cost: float = d.length()+b.p.distance_to(p)*0.75
			var cut: float = d.normalized().dot((p-b.p).normalized())
			if cut < 0.15: cost += 900.0
			for ob in balls:
				if ob.live and ob.id != 0 and ob.id != b.id:
					if Geometry2D.get_closest_point_to_segment(ob.p,white.p,ghost).distance_to(ob.p)<2.0*R: cost += 1300.0
					if Geometry2D.get_closest_point_to_segment(ob.p,b.p,p).distance_to(ob.p)<2.0*R: cost += 1300.0
			if cost < best:
				best = cost
				chosen = d.normalized()
	var err: float = [0.055,0.022,0.006][difficulty]
	aim = chosen.rotated(rng.randf_range(-err,err))
	power = clampf(0.35+best/2400.0,0.45,0.92)
	if best == INF: power = 0.65
	spin = Vector2.ZERO
	shoot()

func setup_audio() -> void:
	effects = AudioStreamPlayer.new()
	add_child(effects)
	effects.max_polyphony = 4
	hit_stream = synth(false,0.095)
	pocket_stream = synth(true,0.17)
	music = AudioStreamPlayer.new()
	add_child(music)
	music.stream = make_music()
	music.volume_db = -25.0
	if music_on: music.play()

func synth(low: bool, duration: float) -> AudioStreamWAV:
	var rate: int = 22050
	var count: int = int(duration*rate)
	var data = PackedByteArray()
	data.resize(count*2)
	for i in range(count):
		var t: float = float(i)/float(rate)
		var f: float = 170.0 if low else 930.0
		var s: float = (sin(TAU*f*t)*0.62+sin(TAU*f*1.71*t)*0.22)*exp(-t*55.0)
		data.encode_s16(i*2,int(s*25000.0))
	var a = AudioStreamWAV.new()
	a.format = AudioStreamWAV.FORMAT_16_BITS
	a.mix_rate = rate
	a.data = data
	return a

func make_music() -> AudioStreamWAV:
	var rate: int = 11025
	var duration: float = 16.0
	var count: int = int(rate*duration)
	var data = PackedByteArray()
	data.resize(count*2)
	var notes = [261.63,329.63,392.00,293.66,349.23,440.0,246.94,293.66,392.0,220.0,261.63,329.63,261.63,329.63,392.0,523.25]
	for i in range(count):
		var t: float = float(i)/rate
		var ix: int = int(t)%notes.size()
		var phase: float = fmod(t,1.0)
		var hz: float = notes[ix]
		var env: float = minf(1.0,phase*18.0)*exp(-phase*3.8)*minf(1.0,(1.0-phase)*14.0)
		var val: float = (sin(TAU*hz*phase)*0.35+sin(TAU*hz*2.0*phase)*0.06+sin(TAU*hz*0.5*phase)*0.22)*env
		data.encode_s16(i*2,int(val*20000.0))
	var a = AudioStreamWAV.new()
	a.format = AudioStreamWAV.FORMAT_16_BITS
	a.mix_rate = rate
	a.loop_mode = AudioStreamWAV.LOOP_FORWARD
	a.loop_end = count
	a.data = data
	return a

func play_effect(a: AudioStreamWAV, db: float) -> void:
	if effects == null or a == null or not sound_on: return
	effects.stream = a
	effects.volume_db = db
	effects.play()

func txt(s: String,p: Vector2,size: int=24,c: Color=Color("#f3e8ce")) -> void:
	draw_string(ThemeDB.fallback_font,p,s,HORIZONTAL_ALIGNMENT_LEFT,-1,size,c)

func panel(rect: Rect2, color: Color, edge: Color=Color("#30443e"), corner: int=12) -> void:
	var style = StyleBoxFlat.new()
	style.bg_color = color
	style.border_color = edge
	style.set_border_width_all(2)
	style.set_corner_radius_all(corner)
	draw_style_box(style,rect)

func button(id: String,label: String,rect: Rect2, selected: bool=false) -> void:
	panel(rect,Color("#70502b") if selected else Color("#202f31"),Color("#e4bd78") if selected else Color("#465b55"))
	var font = ThemeDB.fallback_font
	var size: int = 19
	var width: float = font.get_string_size(label,HORIZONTAL_ALIGNMENT_LEFT,-1,size).x
	txt(label,rect.position+Vector2((rect.size.x-width)*0.5,rect.size.y*0.5+7),size)
	buttons.append({"id":id,"r":rect})

func cue_name(n: int) -> String:
	return "%s %02d" % [FAMILIES[n/8],n%8+1]

func draw_cue(a: Vector2,b: Vector2,id: int,width: float=10.0) -> void:
	var col = Color(CUE_COLORS[id/8])
	var half = a.lerp(b,0.55)
	draw_line(a,b,Color("#101312"),width+4,true)
	draw_line(a,half,Color("#e1c798"),width*0.65,true)
	draw_line(half,b,col,width,true)
	draw_line(half+Vector2(0,-width*0.16),b+Vector2(0,-width*0.16),col.lightened(0.30),width*0.22,true)
	draw_line(a+Vector2(0,-width*0.10),half+Vector2(0,-width*0.10),Color("#f4e1b5"),width*0.17,true)
	for i in range(1,id%8+2):
		var mark = half.lerp(b,float(i)/float(id%8+3))
		draw_line(mark,mark.lerp(b,0.025),Color("#dbbf83"),width+0.7,true)
	draw_line(a,a.lerp(b,0.024),Color("#709ac3"),width*0.65,true)
	draw_line(b,b.lerp(a,0.035),Color("#252628"),width,true)

func draw_table() -> void:
	var felt = Color(FELTS[venue])
	var wood = Color(WOODS[venue])
	draw_rect(Rect2(105,100,1070,570),Color("#080e0d"))
	panel(Rect2(125,125,1030,534),wood.darkened(0.45),Color("#080b0a"),32)
	panel(Rect2(134,134,1012,516),wood,wood.lightened(0.20),26)
	for k in range(8):
		var inset: float = float(k)*2.8
		draw_rect(Rect2(140+inset,140+inset,1000-inset*2,504-inset*2),wood.lightened(0.12-float(k)*0.015),false,1.0)
	draw_rect(Rect2(L-10,T-10,W+20,H+20),felt.darkened(0.52))
	draw_rect(Rect2(L,T,W,H),felt)
	# Fine woven cloth pattern, without texture downloads.
	for k in range(1,46):
		var yy: float = T+float(k)*H/46.0
		draw_line(Vector2(L+2,yy),Vector2(L+W-2,yy),Color(1,1,1,0.018),1.0)
	for k in range(1,94):
		var xx: float = L+float(k)*W/94.0
		draw_line(Vector2(xx,T+2),Vector2(xx,T+H-2),Color(0,0,0,0.018),1.0)
	# Rubber cushion highlights and polished wood inlays.
	for seg in [Vector2(L+34,630),Vector2(650,L+W-34)]:
		for yy in [T-7.0,T+H+7.0]:
			draw_line(Vector2(seg.x,yy),Vector2(seg.y,yy),felt.lightened(0.18),5.0,true)
	for xx in [L-8.0,L+W+8.0]:
		draw_line(Vector2(xx,T+34),Vector2(xx,T+H-34),felt.lightened(0.18),5.0,true)
	for k in range(12):
		var d: float = float(k)*9.0
		draw_rect(Rect2(L+d,T+d,W-2*d,H-2*d),felt.lightened(0.008*float(k)),false,1.0)
	draw_line(Vector2(405,T+5),Vector2(405,T+H-5),Color(1,1,1,0.12),1)
	draw_circle(Vector2(810,392),2,Color(1,1,1,0.38))
	for k in range(1,8):
		for y in [147.0,637.0]:
			draw_circle(Vector2(L+W*float(k)/8.0,y),4,Color("#e5ca98"),true,-1,true)
	for k in range(1,4):
		for x in [147.0,1133.0]:
			draw_circle(Vector2(x,T+H*float(k)/4.0),4,Color("#e5ca98"),true,-1,true)
	for p in POCKETS:
		draw_circle(p,34,Color("#422b22"),true,-1,true)
		draw_circle(p,28,Color("#050908"),true,-1,true)
		draw_arc(p,30,0.1,PI-0.1,18,Color("#aa8758"),3,true)

func draw_ball(b: Ball) -> void:
	var p: Vector2 = b.p
	var color = Color(BALL_COLORS[b.id if b.id <= 8 else b.id-8])
	draw_circle(p+Vector2(3,5),R+2,Color(0,0,0,0.34),true,-1,true)
	draw_circle(p,R,color.darkened(0.32),true,-1,true)
	var base: Color = Color("#f4e9d3") if b.id>8 else color
	for layer in range(8):
		var ratio: float = float(layer)/8.0
		draw_circle(p-Vector2(2.8,3.3)*ratio,R-1.0-float(layer)*1.4,base.darkened(0.16*(1.0-ratio)).lightened(0.15*ratio),true,-1,true)
	if b.id>8:
		var polygon = PackedVector2Array()
		for i in range(13):
			var angle: float = -0.53+float(i)*1.06/12.0
			polygon.append(p+Vector2(cos(angle),sin(angle))*14.0)
		for i in range(13):
			var angle: float = PI-0.53+float(i)*1.06/12.0
			polygon.append(p+Vector2(cos(angle),sin(angle))*14.0)
		draw_colored_polygon(polygon,color)
	if b.id != 0:
		draw_circle(p,7.0,Color("#f5eee1"),true,-1,true)
		var label: String = str(b.id)
		var width: float = ThemeDB.fallback_font.get_string_size(label,HORIZONTAL_ALIGNMENT_LEFT,-1,10).x
		txt(label,p+Vector2(-width/2.0,3.5),10,Color("#16191a"))
	draw_circle(p+Vector2(-5,-6),3.7,Color(1,1,1,0.40),true,-1,true)
	draw_arc(p,R-1,0.45,2.4,16,Color(0,0,0,0.16),2,true)

func draw_aim() -> void:
	var white = get_ball(0)
	if white == null or not white.live or moving or winner >= 0: return
	var origin: Vector2 = white.p
	var length: float = 1000.0
	if absf(aim.x)>0.001:
		length = minf(length,((L+W-R if aim.x>0 else L+R)-origin.x)/aim.x)
	if absf(aim.y)>0.001:
		length = minf(length,((T+H-R if aim.y>0 else T+R)-origin.y)/aim.y)
	var target: Ball = null
	for b in balls:
		if not b.live or b.id == 0: continue
		var offset: Vector2 = b.p-origin
		var projection: float = offset.dot(aim)
		var perp: float = offset.length_squared()-projection*projection
		if projection <= 0 or perp >= 4*R*R: continue
		var dist: float = projection-sqrt(maxf(0.0,4*R*R-perp))
		if dist > 0 and dist < length:
			length = dist
			target = b
	var end: Vector2 = origin+aim*length
	draw_dashed_line(origin+aim*R,end,Color(1,1,1,0.76),2.0,11.0,true,true)
	draw_circle(end,R,Color(1,1,1,0.60),false,2,true)
	if target != null:
		draw_dashed_line(target.p,target.p+(target.p-end).normalized()*95.0,Color("#f6d9a3"),2.0,7.0,true,true)
	draw_cue(origin-aim*(R+12.0+power*35.0),origin-aim*(R+260.0+power*35.0),cue,11.0)

func _draw() -> void:
	buttons.clear()
	draw_rect(Rect2(0,0,1280,720),Color("#0c1819"))
	for i in range(12):
		draw_rect(Rect2(0,float(i)*60,1280,60),Color("#142826").lerp(Color("#091313"),float(i)/11.0))
	if page == "game":
		draw_game()
	elif page == "home":
		draw_home()
	else:
		draw_library()

func draw_game() -> void:
	txt("POOL LEGENDS",36*Vector2.RIGHT+Vector2(0,38),26,Color("#efc37f"))
	txt("CLASSIC TOUR  /  "+VENUES[venue],Vector2(36,62),16,Color("#b6c7b9"))
	button("home","MENU",Rect2(1112,20,132,48))
	panel(Rect2(130,78,360,50),Color("#17272a"),Color("#c49d61") if turn==0 else Color("#394f48"))
	panel(Rect2(790,78,360,50),Color("#17272a"),Color("#c49d61") if turn==1 else Color("#394f48"))
	txt("AHMED   "+group_label(groups[0]),Vector2(149,109),21)
	txt(("CPU" if opponent==0 else "PLAYER 2")+"   "+group_label(groups[1]),Vector2(810,109),21)
	txt(str(game_mode)+" BALL",Vector2(585,109),23,Color("#e4bc79"))
	draw_table()
	for b in balls:
		if b.live: draw_ball(b)
	if not ball_in_hand: draw_aim()
	if ball_in_hand:
		txt("BALL IN HAND",Vector2(520,395),28,Color("#f8e0a3"))
	panel(Rect2(30,667,1220,45),Color("#132324"))
	txt(notice,Vector2(49,696),18)
	button("restart","RACK",Rect2(1125,670,110,38))
	if winner >= 0:
		panel(Rect2(420,295,440,170),Color("#172625"),Color("#d5b16d"),22)
		txt(notice,Vector2(470,352),30)
		button("restart","PLAY AGAIN",Rect2(463,385,354,54),true)
	else:
		panel(Rect2(15,164,94,460),Color("#172727"))
		txt("POWER",Vector2(23,194),16)
		draw_rect(Rect2(48,216,28,235),Color("#0a1113"))
		draw_rect(Rect2(48,216+235*(1-power),28,235*power),Color("#d9ad67"))
		txt("%d%%"%int(power*100),Vector2(33,475),16)
		button("shoot","SHOOT",Rect2(20,500,84,68),not moving and not is_cpu())
		button("spin","SPIN",Rect2(20,578,84,36))
		panel(Rect2(1171,164,94,460),Color("#172727"))
		txt("CUE",Vector2(1200,195),16)
		draw_cue(Vector2(1218,230),Vector2(1218,520),cue,13.0)
		button("cues","CHANGE",Rect2(1174,578,88,36))
	if page == "game" and spin_panel:
		panel(Rect2(470,218,340,330),Color("#142424"),Color("#d7ae69"),20)
		txt("CUE BALL SPIN",Vector2(552,257),22)
		draw_circle(Vector2(640,372),98,Color("#e9e7dc"),true,-1,true)
		draw_circle(Vector2(640,372)+Vector2(spin.x,-spin.y)*85,9,Color("#aa3632"),true,-1,true)
		button("spin_done","DONE",Rect2(500,482,125,45),true)
		button("spin_reset","RESET",Rect2(655,482,125,45))

func group_label(g: int) -> String:
	if game_mode == 9: return ""
	if g == 1: return "SOLIDS"
	if g == 2: return "STRIPES"
	return "OPEN"

var spin_panel: bool = false
var return_page: String = "home"

func draw_home() -> void:
	txt("POOL LEGENDS",Vector2(68,90),54,Color("#f2cf90"))
	txt("CLASSIC TOUR     /     OWNER EDITION",Vector2(72,126),22,Color("#b4c9bb"))
	button("about","ABOUT",Rect2(1080,42,150,52))
	txt("96 CUES   /   14 VENUES   /   ALL UNLOCKED",Vector2(70,177),20,Color("#e5bf7e"))
	panel(Rect2(55,205,670,435),Color("#142523"),Color("#52675c"),24)
	txt("SELECT MATCH",Vector2(88,249),27)
	button("mode8","8 BALL",Rect2(90,272,290,72),game_mode==8)
	button("mode9","9 BALL",Rect2(399,272,290,72),game_mode==9)
	button("cpu","VS CPU",Rect2(90,365,190,58),opponent==0)
	button("local","2 PLAYERS",Rect2(294,365,190,58),opponent==1)
	button("practice","PRACTICE",Rect2(498,365,190,58),opponent==2)
	button("easy","EASY",Rect2(90,447,190,48),difficulty==0)
	button("normal","NORMAL",Rect2(294,447,190,48),difficulty==1)
	button("hard","HARD",Rect2(498,447,190,48),difficulty==2)
	button("play","PLAY NOW",Rect2(90,524,598,78),true)
	panel(Rect2(750,205,480,435),Color("#172725"),Color("#52675c"),24)
	txt("YOUR COLLECTION",Vector2(780,249),26)
	button("venues",VENUES[venue],Rect2(780,268,420,62))
	button("cues",cue_name(cue),Rect2(780,345,420,62))
	draw_cue(Vector2(808,435),Vector2(1170,435),cue,13.0)
	button("music","MUSIC "+("ON" if music_on else "OFF"),Rect2(780,471,205,52),music_on)
	button("sound","SFX "+("ON" if sound_on else "OFF"),Rect2(995,471,205,52),sound_on)
	txt("MATCH WINS  "+str(wins),Vector2(783,577),22,Color("#d9be8a"))
	txt("Ahmed Nasr   /   Beni Suef, Egypt",Vector2(70,689),19,Color("#aabcb2"))

func draw_library() -> void:
	txt("POOL LEGENDS   /   "+page.to_upper(),Vector2(45,62),34,Color("#f2cf90"))
	button("back","BACK",Rect2(1090,25,140,55))
	if page == "about":
		panel(Rect2(160,130,960,440),Color("#172725"),Color("#d1ae72"),25)
		txt("POOL LEGENDS: CLASSIC TOUR",Vector2(225,210),37)
		txt("Owner Edition - Native 2.0 alpha",Vector2(225,262),27,Color("#d6b77c"))
		txt("Owner: Ahmed Nasr",Vector2(225,335),27)
		txt("Governorate: Beni Suef",Vector2(225,385),27)
		txt("Country: Egypt",Vector2(225,435),27)
		txt("Independent game. Not affiliated with Geewa.",Vector2(225,510),20,Color("#b7c9bd"))
	elif page == "venues":
		for i in range(14):
			var col: int = i%4
			var row: int = i/4
			var r = Rect2(42+col*300,105+row*143,285,130)
			button("venue_"+str(i),VENUES[i],r,i==venue)
			draw_rect(Rect2(r.position+Vector2(30,14),Vector2(225,37)),Color(WOODS[i]))
			draw_rect(Rect2(r.position+Vector2(38,19),Vector2(209,27)),Color(FELTS[i]))
	elif page == "cues":
		txt("All 96 cues unlocked",Vector2(50,101),20,Color("#b5c6ba"))
		for i in range(24):
			var n: int = cue_page*24+i
			var col: int = i%6
			var row: int = i/6
			var r = Rect2(42+col*199,120+row*132,190,120)
			button("cue_"+str(n),cue_name(n),r,n==cue)
			draw_cue(r.position+Vector2(13,86),r.position+Vector2(176,86),n,9.0)
		button("prev","PREVIOUS",Rect2(48,655,185,48))
		txt("PAGE %d / 4"%(cue_page+1),Vector2(562,689),20)
		button("next","NEXT",Rect2(1050,655,185,48))

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed and touch_id == -1:
			touch_id = event.index
			handle_press(event.position)
		elif not event.pressed and event.index == touch_id:
			touch_id = -1
			drag_power = false
	elif event is InputEventScreenDrag and event.index == touch_id:
		handle_drag(event.position)
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and touch_id == -1:
		if event.pressed: handle_press(event.position)
		else: drag_power = false
	elif event is InputEventMouseMotion and touch_id == -1 and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		handle_drag(event.position)

func handle_drag(p: Vector2) -> void:
	if page != "game" or moving or is_cpu() or winner >= 0: return
	if spin_panel:
		var diff = (p-Vector2(640,372))/85.0
		if diff.length()<1.4: spin = Vector2(diff.x,-diff.y).limit_length(1)
	elif drag_power:
		power = clampf((451.0-p.y)/235.0,0.05,1.0)
	elif Rect2(L,T,W,H).has_point(p) and not ball_in_hand:
		var v = p-get_ball(0).p
		if v.length()>4.0: aim = v.normalized()
	queue_redraw()

func handle_press(p: Vector2) -> void:
	if page == "game" and spin_panel:
		if Rect2(500,482,125,45).has_point(p): spin_panel = false
		elif Rect2(655,482,125,45).has_point(p): spin = Vector2.ZERO
		else: handle_drag(p)
		queue_redraw()
		return
	for b in buttons:
		if b["r"].has_point(p):
			action(str(b["id"]))
			queue_redraw()
			return
	if page != "game" or moving or is_cpu() or winner>=0: return
	if Rect2(25,211,70,245).has_point(p):
		drag_power = true
		handle_drag(p)
	elif Rect2(L,T,W,H).has_point(p):
		if ball_in_hand:
			if clear_position(p):
				var white = get_ball(0)
				white.p = p
				white.live = true
				ball_in_hand = false
				notice = "Aim and shoot"
		else:
			handle_drag(p)
	queue_redraw()

func action(id: String) -> void:
	match id:
		"home": page="home"
		"back": page=return_page
		"about","venues","cues":
			return_page=page
			page=id
		"mode8": game_mode=8
		"mode9": game_mode=9
		"cpu": opponent=0
		"local": opponent=1
		"practice": opponent=2
		"easy": difficulty=0
		"normal": difficulty=1
		"hard": difficulty=2
		"play","restart":
			reset_game()
			page="game"
		"shoot":
			if not is_cpu(): shoot()
		"spin":
			if not moving and not is_cpu(): spin_panel=true
		"prev": cue_page=posmod(cue_page-1,4)
		"next": cue_page=posmod(cue_page+1,4)
		"music":
			music_on=not music_on
			if music != null:
				if music_on: music.play()
				else: music.stop()
			save_settings()
		"sound":
			sound_on=not sound_on
			save_settings()
		_:
			if id.begins_with("venue_"):
				venue=int(id.substr(6))
				save_settings()
			elif id.begins_with("cue_"):
				cue=int(id.substr(4))
				save_settings()
