import org.w3c.dom.HTMLCanvasElement
import org.khronos.webgl.WebGLRenderingContext as GL
import vision.gears.webglmath.*
import kotlin.js.Date
import kotlin.math.*

class Scene(
    val gl: WebGL2RenderingContext
) : UniformProvider("scene") {
    val vsTrafo = Shader(gl, GL.VERTEX_SHADER, "trafo-vs.glsl")

    val fsTextured = Shader(gl, GL.FRAGMENT_SHADER, "textured-fs.glsl")
    val fsSolid = Shader(gl, GL.FRAGMENT_SHADER, "solid-fs.glsl")
    val fsAnimated = Shader(gl, GL.FRAGMENT_SHADER, "animated-fs.glsl")

    val gameObjects = ArrayList<GameObject>()
    val quadGeometry = TexturedQuadGeometry(gl)

    //region Player
    val playerProgram = Program(gl, vsTrafo, fsAnimated)
    val playerSpriteFrames = 8f
    val playerMaterial = Material(playerProgram).apply {
        this["colorTexture"]?.set(
            Texture2D(gl, "media/platformer_sprites_base.png")
        )
        this["texBaseOffset"]?.set(-0.02f, 0.02f)
        this["texOffset"]?.set(0f, 0f)
        this["size"]?.set(playerSpriteFrames)
    }
    val playerMesh = Mesh(playerMaterial, quadGeometry)
    val player = GameObject(playerMesh).apply {
        move = object : GameObject.Motion(this) {
            val maxWalkSpeed = 2.5f
            val walkAcceleration = 10f
            val maxRunSpeed = 6f
            val runAcceleration = 20f
            val jumpAcceleration = 10f
            val gravity = 10f
            val slowingForce = 5f
            var speed = Speed()
            var frame = Vec2(0f, 0.25f)
            var lastAnimationChange = 0f
            var jumping = false
            var onGround = true
            var running = false
            var changed: Boolean = false
            var lastShot = 0f
            override operator fun invoke(
                dt: Float,
                t: Float,
                keysPressed: Set<String>,
                interactors: ArrayList<GameObject>,
                spawn: ArrayList<GameObject>
            ): Boolean {
                var dt = dt
                if (dt > 0.5f) {
                    dt = 0f
                    println("game paused")
                }
                changed = false
                if (position.y < -20) position.set(Vec3(0f))
                running = keysPressed.contains("SHIFT")
                //setting movement limit
                if (running) speed.xLimit = maxRunSpeed
                else speed.xLimit = maxWalkSpeed

                if (keysPressed.contains("A")) {
                    scale[0] = -scale[0].absoluteValue
                    speed.x -= (if (running) runAcceleration else walkAcceleration) * dt
                    if (t - lastAnimationChange >= 1 / maxWalkSpeed / 10 && !jumping) {
                        animate(if (running) "running" else "walking", 8)
                        lastAnimationChange = t
                    }
                }

                if (keysPressed.contains("D")) {
                    scale[0] = scale[0].absoluteValue
                    speed.x += (if (running) runAcceleration else walkAcceleration) * dt
                    if (t - lastAnimationChange >= 1 / maxWalkSpeed / 10 && !jumping) {
                        animate(if (running) "running" else "walking", 8)
                        lastAnimationChange = t
                    }
                }
                if (keysPressed.contains("SPACE")) {
                    if (!jumping && onGround) {
                        speed.y += jumpAcceleration
                        jumping = true
                    }
                }
                if (keysPressed.contains("E")) {
                    if (t - lastShot > 0.5f) {
                        spawn.add(spawnBullet(7.0f))
                        lastShot = t
                    }
                }
                if (keysPressed.contains("Q")) {
                    if (t - lastShot > 0.5f) {
                        spawn.add(spawnBullet(-7.0f))
                        lastShot = t
                    }
                }
//                if (keysPressed.contains("T")) {
//                    if(t- lastSpawn > 1f) {
//                        spawn.add(spawnTarget(Vec3(position.x, position.y + heightHalf*2 + 0.5f, 0.5f)))
//                        lastSpawn = t
//                    }
//                }
                if (!changed && t - lastAnimationChange >= 0.3f && !jumping) {
                    frame = Vec2(0f, 0.25f)
                    lastAnimationChange = t
                }
                //gravity
                if (!onGround) speed.y -= gravity * dt
                println("speed x:${speed.x} y: ${speed.y}")
                position.x += speed.x * dt
                position.y += speed.y * dt

                speed.x += if (speed.x < 0) slowingForce * dt else -slowingForce * dt

                onGround = false
                for (gameObject in interactors) {
                    if (gameObject != this@apply) {
                        //position.set(gameObject.collide(this@apply))
                        var collisionMove = gameObject.collide(this@apply)
                        println("collisionmove-x:${collisionMove.x}, y:${collisionMove.y}")
                        position.y += collisionMove.y
                        if (collisionMove.y > 0f) {
                            jumping = false
                            speed.y = 0f
                            onGround = true
                        }
                        if (collisionMove.y < 0f)
                            speed.y = 0f

                        collisionMove = gameObject.collide(this@apply)
                        position.x += collisionMove.x

                    }
                }


                playerMaterial.apply {
                    this["texOffset"]?.set(frame)
                }
                return true
            }

//                "Running",  //0,0 -> 0,7
//                "PreAttack",//1,0 -> 1,3
//                "Attack",   //1,4 -> 1,7
//                "Dying",    //2,2 -> 2,7
//                "Archery",  //3,4 -> 3,7
//                "Walking",  //4,0 -> 4,7
//                "Jump",     //5,2 -> 5,7
//                "UpStair",  //6,0 -> 6,7
//                "DownStair" //7,0 -> 7,7
            fun animate(animation: String, frames: Int) {
                frame.y = when (animation) {
                    "running" -> 0f
                    "walking" -> 0.5f
                    else -> 0f
                }
                val oneFrame = 1 / playerSpriteFrames
                frame.x += (oneFrame)
                frame.x %= oneFrame * frames
                changed = true
            }
        }
    }


    init {
        player.widthHalf = 0.5f
        gameObjects.add(player)
    }
//endregion

    //region Platform
    val platformProgram = Program(gl, vsTrafo, fsSolid)
    val platformMaterial = Material(platformProgram).apply {
        this["color"]?.set(1f, 0.8f, 0f, 1f)
    }
    val platformMesh = Mesh(platformMaterial, quadGeometry)

    init {
        val roomLength = 20f
        val floor = GameObject(platformMesh)
        gameObjects += floor
        floor.scale.set(roomLength, 4f, 0.5f)
        floor.position.y = -5f
        val rightWall = GameObject(platformMesh)
        gameObjects += rightWall
        rightWall.scale.set(3f, roomLength, 0.5f)
        rightWall.position.x = (roomLength + 3)
        val leftWall = GameObject(platformMesh)
        gameObjects += leftWall
        leftWall.scale.set(3f, 15f, 0.5f)
        leftWall.position.x = -(roomLength + 3)
        val floor2 = GameObject(platformMesh)
        gameObjects += floor2
        floor2.scale.set(8f, 4f, 0.5f)
        floor2.position.x = -34f
        val leftWall2 = GameObject(platformMesh)
        gameObjects += leftWall2
        leftWall2.scale.set(5f, 15f, 0.5f)
        leftWall2.position.x = -(roomLength + 20)
        val floatingPlatform = GameObject(platformMesh)
        gameObjects += floatingPlatform
        floatingPlatform.scale.set(2f, 0.4f, 0.5f)
        floatingPlatform.position.x = 4f
        floatingPlatform.position.y = 3f
        val floatingPlatform2 = GameObject(platformMesh)
        gameObjects += floatingPlatform2
        floatingPlatform2.scale.set(2f, 0.4f, 0.5f)
        floatingPlatform2.position.x = 12f
        floatingPlatform2.position.y = 7f
        val floatingPlatform3 = GameObject(platformMesh)
        gameObjects += floatingPlatform3
        floatingPlatform3.scale.set(2f, 0.4f, 0.5f)
        floatingPlatform3.position.x = -13f
        floatingPlatform3.position.y = 11f
        val floatingPlatform4 = GameObject(platformMesh)
        gameObjects += floatingPlatform4
        floatingPlatform4.scale.set(2f, 0.4f, 0.5f)
        floatingPlatform4.position.x = -8f
        floatingPlatform4.position.y = 7f
    }
    //endregion


    //region Bullet
    val bulletProgram = Program(gl, vsTrafo, fsTextured)
    val bulletMaterial = Material(bulletProgram).apply {
        this["colorTexture"]?.set(
            Texture2D(gl, "media/raider.png")
        )
    }
    val bulletMesh = Mesh(bulletMaterial, quadGeometry)

    fun spawnBullet(speed: Float): GameObject {

        val bullet = GameObject(bulletMesh).apply {
            move = object : GameObject.Motion(this) {
                override operator fun invoke(
                    dt: Float,
                    t: Float,
                    keysPressed: Set<String>,
                    interactors: ArrayList<GameObject>,
                    spawn: ArrayList<GameObject>
                ): Boolean {
                    position.x += speed * dt
                    for (gameObject in interactors) {
                        val col = gameObject.collide(this@apply)
                        if (!col.x.equals(0f) || !col.y.equals(0f)) {
                            println("bullet collided ${!col.x.equals(0f) || !col.y.equals(0f)}")
                            spawn += spawnExplosion(this@apply.position, 0.5f)
                            gameObject.alive = false
                            return false
                        }
                    }
                    return true
                }
            }
        }

        bullet.scale.set(0.2f, 0.1f, 0.5f)
        bullet.heightHalf = 0.2f
        bullet.position.x = player.position.x + if (speed > 0f) player.widthHalf * 2 + 0.2f else -player.widthHalf * 2 - 0.2f
        bullet.position.y = player.position.y + player.heightHalf/2
        return bullet
    }
    //endregion


    //region explosion
    val explosionProgram = Program(gl, vsTrafo, fsAnimated)
    val explosionSpriteFrames = 6f
    val explosionMaterial = Material(explosionProgram).apply {
        this["colorTexture"]?.set(
            Texture2D(gl, "media/boom.png")
        )
        //this["texBaseOffset"]?.set(-0.02f, 0.02f)
        this["texOffset"]?.set(0f, 0f)
        this["size"]?.set(explosionSpriteFrames)
    }
    val explosionMesh = Mesh(explosionMaterial, quadGeometry)
    fun spawnExplosion(pos : Vec3, size: Float) : GameObject {
        val explosion = GameObject(explosionMesh).apply {
            move = object : GameObject.Motion(this) {
                val timeBetweenFrames = 0.05f
                var lastFrame = 0f
                var nextY = 0f
                override operator fun invoke(
                    dt: Float,
                    t: Float,
                    keysPressed: Set<String>,
                    interactors: ArrayList<GameObject>,
                    spawn: ArrayList<GameObject>
                ): Boolean {

                    val oneFrame = 1 / explosionSpriteFrames
                    if(t-lastFrame > timeBetweenFrames) {
                        nextY += (oneFrame)
                        lastFrame = t
                    }
                    if(nextY >= 1f )    return false

                    explosionMaterial.apply {
                        this["texOffset"]?.set(0f, nextY)
                    }
                    return true
                }
            }
        }
        explosion.position.set(Vec3(pos))
        explosion.scale.set(size, size, 0.5f)
        return explosion
    }

    //endregion explosion


    //region target
    val targetProgram = Program(gl, vsTrafo, fsTextured)
    val targetMaterial = Material(targetProgram).apply {
        this["colorTexture"]?.set(
            Texture2D(gl, "media/asteroid.png")
        )
    }
    val targetMesh = Mesh(targetMaterial, quadGeometry)

    fun spawnTarget(pos: Vec3): GameObject {
        println("target x:${pos.x}, y:${pos.y}")
        val target = GameObject(targetMesh).apply {
            move = object : GameObject.Motion(this) {
                override operator fun invoke(
                    dt: Float,
                    t: Float,
                    keysPressed: Set<String>,
                    interactors: ArrayList<GameObject>,
                    spawn: ArrayList<GameObject>
                ): Boolean {
                    if(!alive){
                        spawn += spawnExplosion(this@apply.position, 1f)
                        return false
                    }
                    return true
                }
            }
        }
        target.position.set(Vec3(pos))
        return target
    }
    //endregion

    fun handleMouseClick(x: Int, y: Int, canvas: HTMLCanvasElement){
        val rect = canvas.getBoundingClientRect()
        val mouseX = (x - rect.left).toFloat()
        val mouseY = (y - rect.top).toFloat()
        val ndcX = (mouseX / canvas.width.toFloat()) * 2f - 1f
        val ndcY = 1f - (mouseY / canvas.height.toFloat()) * 2f
        val inv = Mat4(camera.viewProjMatrix)   // create a copy
        inv.invert()
        val worldPos = inv * Vec4(ndcX, ndcY, 0f, 1f)
        gameObjects+= spawnTarget (worldPos.xyz / worldPos.w)
    }

    val camera = OrthoCamera()

    fun resize(gl: WebGL2RenderingContext, canvas: HTMLCanvasElement) {
        gl.viewport(0, 0, canvas.width, canvas.height)
        camera.windowSize.set(10f, 10f)
        camera.setAspectRatio((canvas.width / canvas.height).toFloat())
        //LABTODO: set camera aspect ratio
    }

    val timeAtFirstFrame = Date().getTime()
    var timeAtLastFrame = timeAtFirstFrame

    @Suppress("UNUSED_PARAMETER")
    fun update(gl: WebGL2RenderingContext, keysPressed: Set<String>) {

        val timeAtThisFrame = Date().getTime()
        val dt = (timeAtThisFrame - timeAtLastFrame).toFloat() / 1000.0f
        val t = (timeAtThisFrame - timeAtFirstFrame).toFloat() / 1000.0f
        timeAtLastFrame = timeAtThisFrame

        gl.enable(GL.BLEND)
        gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA)


        // clear the screen
        gl.clearColor(0.2f, 0.0f, 0.5f, 1.0f)
        gl.clearDepth(1.0f)
        gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)

        gl.useProgram(playerProgram.glProgram)

        val spawn = ArrayList<GameObject>()
        val killList = ArrayList<GameObject>()

        gameObjects.forEach { gameObject -> gameObject.update() }

        gameObjects.forEach {
            if (!it.move(dt, t, keysPressed, gameObjects, spawn))
                killList.add(it)
        }

        killList.forEach { gameObjects.remove(it) }
        spawn.forEach { gameObjects.add(it) }

        gameObjects.forEach { gameObject -> gameObject.update() }
        gameObjects.forEach { gameObject -> gameObject.draw(camera) }
        camera.position.set(player.position)
        camera.update()


    }
}
