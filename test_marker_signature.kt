import kotlin.reflect.full.valueParameters
import com.google.maps.android.compose.MarkerComposable

fun main() {
    val method = ::MarkerComposable
    for (param in method.valueParameters) {
        println(param.name)
    }
}
