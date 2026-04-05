import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.*
import kotlin.math.sqrt


open class GameObject(vararg meshes: Mesh) : UniformProvider("gameObject") {

    val position = Vec3()
    var roll = 0.0f
    val scale by Vec3(1.0f, 1.0f, 1.0f)
    val modelMatrix by Mat4()
    var heightHalf = 1.0f
    var widthHalf = 1.0f
    var alive = true


    init {
        addComponentsAndGatherUniforms(*meshes)
    }

    fun update() {

        modelMatrix.set().scale(scale).rotate(roll).translate(position)
    }

    //let`s assume everything is a square fn
    fun collide(otherObject : GameObject): Vec2 {

        //circle collision
        if(otherObject === this) return Vec2(0f)
        val offset = Vec2()
        val bottomLeft = (modelMatrix * Vec4(-widthHalf, -heightHalf, 0.5f, 1f)).xy
        val topRight = (modelMatrix * Vec4(widthHalf, heightHalf, 0.5f, 1f)).xy
        var testX = otherObject.position.x
        var testY = otherObject.position.y
        //which side(s) to check
        if (otherObject.position.x < bottomLeft.x){     //left
            testX = bottomLeft.x

        }
        else if(otherObject.position.x > topRight.x) {  //right
            testX = topRight.x

        }
        if (otherObject.position.y < bottomLeft.y) {    //bottom
            testY = bottomLeft.y

        }
        else if(otherObject.position.y > topRight.y) {   //top
            testY = topRight.y

        }
        val distX = otherObject.position.x - testX
        val distY = otherObject.position.y - testY
        val distance = sqrt( (distX*distX) + (distY*distY) );
        if (distance <= otherObject.heightHalf) {

            //println("pos-x:${newPos.x}, y:${newPos.y} / object:bl-x:${bottomLeft.x}, y:${bottomLeft.y}; tr-x:${topRight.x}, y:${topRight.y}, dist-x:${distX}, y:${distY}, radius-dist-x:${otherObject.heightHalf-distX}, y:${otherObject.heightHalf-distY}")

            if(distX<0) offset.x = -1 - distX else if(distX>0) offset.x = 1-distX
            if(distY<0) offset.y = -1 - distY else if(distY>0) offset.y = 1-distY
            return offset
        }
        return Vec2();
    }

    open class Motion(val gameObject: GameObject) {
        open operator fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {
            return true
        }
    }

    var move = Motion(this)

}