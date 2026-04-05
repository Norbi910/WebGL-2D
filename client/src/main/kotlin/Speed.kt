import vision.gears.webglmath.Vec4


class Speed() {

    var x = 0f
        set(value) {
            field = if(value >= xLimit)
                xLimit
            else if(value <= -xLimit)
                -xLimit
            else value
        }
    var y = 0f
        set(value) {
            field = if(value >= yLimit)
                yLimit
            else if(value <= -yLimit)
                -yLimit
            else value
        }

    var xLimit = 100f
    var yLimit = 100f
}