package dev.quickqr.anupam.core.qr

import kotlin.math.abs
import kotlin.math.min

object LiquidComponentTracer {

    private data class GridEdge(
        val startX: Int,
        val startY: Int,
        val endX: Int,
        val endY: Int,
        val dir: Int,
        var used: Boolean = false
    )

    private data class GridPoint(val x: Int, val y: Int)

    fun extractComponents(size: Int, activeCells: BooleanArray): List<List<Int>> {
        val visited = BooleanArray(size * size)
        val components = mutableListOf<List<Int>>()
        val queue = IntArray(size * size)

        for (r in 0 until size) {
            for (c in 0 until size) {
                val startIdx = r * size + c
                if (!activeCells[startIdx] || visited[startIdx]) continue
                val comp = mutableListOf<Int>()
                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                while (head < tail) {
                    val idx = queue[head++]
                    comp.add(idx)
                    val cr = idx / size
                    val cc = idx % size
                    if (cr > 0) {
                        val up = (cr - 1) * size + cc
                        if (activeCells[up] && !visited[up]) {
                            visited[up] = true
                            queue[tail++] = up
                        }
                    }
                    if (cr + 1 < size) {
                        val down = (cr + 1) * size + cc
                        if (activeCells[down] && !visited[down]) {
                            visited[down] = true
                            queue[tail++] = down
                        }
                    }
                    if (cc > 0) {
                        val left = cr * size + (cc - 1)
                        if (activeCells[left] && !visited[left]) {
                            visited[left] = true
                            queue[tail++] = left
                        }
                    }
                    if (cc + 1 < size) {
                        val right = cr * size + (cc + 1)
                        if (activeCells[right] && !visited[right]) {
                            visited[right] = true
                            queue[tail++] = right
                        }
                    }
                }
                components.add(comp)
            }
        }
        return components
    }

    fun buildComponentPaths(
        size: Int,
        activeCells: BooleanArray,
        cornerRadiusRatio: Float
    ): List<QrPathData> {
        val components = extractComponents(size, activeCells)
        val stamp = IntArray(size * size)
        var currentStamp = 0
        val result = ArrayList<QrPathData>(components.size)

        for (comp in components) {
            currentStamp++
            for (idx in comp) stamp[idx] = currentStamp

            val edges = ArrayList<GridEdge>(comp.size * 4)
            val outgoing = HashMap<Int, MutableList<GridEdge>>(comp.size * 2)
            val stride = size + 1

            fun isComp(c: Int, r: Int): Boolean {
                if (c !in 0 until size || r !in 0 until size) return false
                return stamp[r * size + c] == currentStamp
            }

            fun addEdge(sx: Int, sy: Int, ex: Int, ey: Int, dir: Int) {
                val e = GridEdge(sx, sy, ex, ey, dir)
                edges.add(e)
                val key = sy * stride + sx
                outgoing.getOrPut(key) { ArrayList(2) }.add(e)
            }

            for (idx in comp) {
                val r = idx / size
                val c = idx % size
                if (!isComp(c, r - 1)) addEdge(c, r, c + 1, r, 0)
                if (!isComp(c + 1, r)) addEdge(c + 1, r, c + 1, r + 1, 1)
                if (!isComp(c, r + 1)) addEdge(c + 1, r + 1, c, r + 1, 2)
                if (!isComp(c - 1, r)) addEdge(c, r + 1, c, r, 3)
            }

            val sink = QrPathSink()
            for (seed in edges) {
                if (seed.used) continue
                val loop = ArrayList<GridPoint>(16)
                var curr = seed
                while (!curr.used) {
                    curr.used = true
                    loop.add(GridPoint(curr.startX, curr.startY))
                    val nextKey = curr.endY * stride + curr.endX
                    val candidates = outgoing[nextKey] ?: break
                    val next = pickNextEdge(candidates, curr.dir) ?: break
                    curr = next
                    if (curr === seed) break
                }
                if (loop.size >= 3) {
                    val simplified = simplifyOrthogonalLoop(loop)
                    appendRoundedLoop(sink, simplified, cornerRadiusRatio)
                }
            }
            result.add(sink.build(evenOdd = true))
        }
        return result
    }

    private fun pickNextEdge(candidates: List<GridEdge>, incomingDir: Int): GridEdge? {
        val order = intArrayOf(
            (incomingDir + 1) and 3,
            incomingDir,
            (incomingDir + 3) and 3,
            (incomingDir + 2) and 3
        )
        for (targetDir in order) {
            for (candidate in candidates) {
                if (!candidate.used && candidate.dir == targetDir) return candidate
            }
        }
        return candidates.firstOrNull { !it.used }
    }

    private fun simplifyOrthogonalLoop(points: List<GridPoint>): List<GridPoint> {
        val n = points.size
        val result = ArrayList<GridPoint>(n)
        for (i in 0 until n) {
            val prev = points[(i - 1 + n) % n]
            val curr = points[i]
            val next = points[(i + 1) % n]
            val collinearX = prev.x == curr.x && curr.x == next.x
            val collinearY = prev.y == curr.y && curr.y == next.y
            if (!collinearX && !collinearY) {
                result.add(curr)
            }
        }
        return result
    }

    private fun appendRoundedLoop(
        sink: QrPathSink,
        pts: List<GridPoint>,
        cornerRadiusRatio: Float
    ) {
        val m = pts.size
        if (m < 3) return
        val k = 0.55228475f
        val clampedRatio = cornerRadiusRatio.coerceIn(0f, 0.5f)
        var lastX = Float.NaN
        var lastY = Float.NaN

        for (i in 0 until m) {
            val prev = pts[(i - 1 + m) % m]
            val curr = pts[i]
            val next = pts[(i + 1) % m]

            val dxIn = (curr.x - prev.x).coerceIn(-1, 1).toFloat()
            val dyIn = (curr.y - prev.y).coerceIn(-1, 1).toFloat()
            val dxOut = (next.x - curr.x).coerceIn(-1, 1).toFloat()
            val dyOut = (next.y - curr.y).coerceIn(-1, 1).toFloat()

            val lenIn = (abs(curr.x - prev.x) + abs(curr.y - prev.y)).toFloat()
            val lenOut = (abs(next.x - curr.x) + abs(next.y - curr.y)).toFloat()
            val r = min(clampedRatio, min(lenIn, lenOut) * 0.5f)

            val startX = curr.x - dxIn * r
            val startY = curr.y - dyIn * r
            val endX = curr.x + dxOut * r
            val endY = curr.y + dyOut * r

            if (i == 0) {
                sink.moveTo(startX, startY)
            } else if (abs(startX - lastX) > 1e-4f || abs(startY - lastY) > 1e-4f) {
                sink.lineTo(startX, startY)
            }

            if (r > 1e-4f) {
                val c1x = startX + dxIn * r * k
                val c1y = startY + dyIn * r * k
                val c2x = endX - dxOut * r * k
                val c2y = endY - dyOut * r * k
                sink.cubicTo(c1x, c1y, c2x, c2y, endX, endY)
                lastX = endX
                lastY = endY
            } else {
                lastX = startX
                lastY = startY
            }
        }
        sink.close()
    }
}
