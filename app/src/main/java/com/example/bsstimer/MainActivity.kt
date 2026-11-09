package com.example.bsstimer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.bsstimer.ui.theme.BssTimerTheme
import kotlinx.coroutines.delay
import androidx.core.content.edit
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.width
import kotlin.time.Duration.Companion.milliseconds


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var menu by remember { mutableStateOf("menu") }
            var reductionRespawn by remember { mutableStateOf("0") }
            BssTimerTheme {
                when (menu) {
                    "planter" -> {
                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )

                            Box(modifier = Modifier.fillMaxSize()) {
                                Row {
                                    Button(onClick = { menu = "swirled" }) {
                                        Text("swirled")
                                    }
                                    Button(onClick = { menu = "caustic" }) {
                                        Text("caustic")
                                    }

                                }
                                Button(
                                    onClick = { menu = "menu" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("menu")
                                }
                            }
                        }


                    }

                    "menu" -> {
                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )
                            Row {
                                Button(onClick = { menu = "planter" }) { Text("planter") }
                                Button(onClick = { menu = "dispenser" }) { Text("dispenser ") }

                            }
                            Row {
                                Button(onClick = { menu = "beesmas" }) { Text("beesmas ") }
                                Button(onClick = {
                                    menu = "Puff/Mondo"
                                }) { Text("Puff/Mondo (in maintenance)") }

                            }
                            Row {
                                Button(onClick = {
                                    menu = "boss"
                                }) { Text("boss (in maintenance)") }
                            }


                            Spacer(modifier = Modifier.height(20.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = reductionRespawn,
                                    onValueChange = { nouveauTexte ->
                                        reductionRespawn = nouveauTexte
                                    },
                                    label = { Text("Respawn (%)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(180.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Button(onClick = {

                                }) {
                                    Text("OK")
                                }
                            }
                            }
                    }


                    "swirled" -> {
                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )


                            Row {
                                Button(onClick = { menu = "Plastic in coconut" }) {
                                    Text("Plastic in coconut")
                                }
                                Button(onClick = { menu = "Candy in cactus" }) {
                                    Text("Candy in cactus")
                                }

                            }
                            Row {
                                Button(onClick = { menu = "Red clay in sunflower" }) {
                                    Text("Red clay in sunflower")
                                }
                                Button(onClick = { menu = "Blue clay in spider" }) {
                                    Text("Blue clay in spider")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Tacky in pumpking" }) {
                                    Text("Tacky in pumpking")
                                }
                                Button(onClick = { menu = "Pesticide in strawberry" }) {
                                    Text("Pesticide in strawberry")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Heat treated in blue flower" }) {
                                    Text("Heat treated in blue flower")
                                }
                                Button(onClick = { menu = "Hydroponic in mushroom" }) {
                                    Text("Hydroponic in mushroom")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Petal in straw" }) {
                                    Text("Petal in straw")
                                }

                            }



                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "planter" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("planter")
                                }
                            }


                        }

                    }

                    "Plastic in coconut" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer plastic in coconut"

                            )
                            TimerItem("Plastic in coconut",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "swirled" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("swirled")


                                }


                            }


                        }


                    }
                    "Candy in cactus" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer candy in cactus"

                            )
                            TimerItem("candy in cactus",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "swirled" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("swirled")


                                }


                            }


                        }


                    }
                    "Red clay in sunflower" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Red clay in sunflower"

                            )
                            TimerItem("Red clay in sunflower",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "swirled" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("swirled")


                                }


                            }


                        }


                    }
                    "Blue clay in spider" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer blue clay in spider"

                            )
                            TimerItem("blue clay in spider",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "swirled" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("swirled")


                                }


                            }


                        }


                    }
                    "Tacky in pumpking" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer tacky in pumpking"

                            )
                            TimerItem("tacky in pumpking",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "swirled" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("swirled")


                                }


                            }


                        }


                    }
                    "Pesticide in strawberry" ->{

                            Column {
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                            text = "timer Pesticide in strawberry "


                        )
                        TimerItem("Pesticide in strawberry",3110400)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = { menu = "swirled" },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text("swirled")




                            }




                        }




                    }




                    }
                    "Heat treated in blue flower" ->{

                            Column {
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                            text = "timer Heat treated in blue flower "


                        )
                        TimerItem("Heat treated in blue flower",3110400)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = { menu = "swirled" },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text("swirled")




                            }




                        }




                    }




                }
                    "Hydroponic in mushroom" ->{

                            Column {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "timer Hydroponic in mushroom  "


                        )
                        TimerItem("Hydroponic in mushroom ",3110400)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = { menu = "swirled" },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text("swirled")




                            }




                        }




                    }




                }
                    "Petal in straw" ->{

                            Column {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "timer Petal in straw "


                        )
                        TimerItem("Petal in straw",3110400)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = { menu = "swirled" },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text("swirled")




                            }




                        }




                    }




                }
                    "caustic" -> {
                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )


                            Row {
                                Button(onClick = { menu = "Plastic in rose" }) {
                                    Text("Plastic in rose")
                                }
                                Button(onClick = { menu = "Candy in mountain" }) {
                                    Text("Candy in mountain")
                                }

                            }
                            Row {
                                Button(onClick = { menu = "Blue clay in clover" }) {
                                    Text("Blue clay in clover")
                                }
                                Button(onClick = { menu = "Red clay in clover" }) {
                                    Text("Red clay in clover")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Tacky in bamboo" }) {
                                    Text("Tacky in bamboo")
                                }
                                Button(onClick = { menu = "Heat treated in coconut" }) {
                                    Text("Heat treated in coconut")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Hydroponic in coconut" }) {
                                    Text("Hydroponic in coconut")
                                }
                                Button(onClick = { menu = "Petal in dandelion" }) {
                                    Text("Petal in dandelion")
                                }
                            }


                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "planter" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("planter")
                                }
                            }


                        }

                    }
                    "Plastic in rose" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer plastic in rose"

                            )
                            TimerItem("Plastic in rose",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Candy in mountain" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer candy in mountain"

                            )
                            TimerItem("candy in mountain",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Blue clay in clover" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer blue clay in clover"

                            )
                            TimerItem("blue clay in clover",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Red clay in clover" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Red clay in clover"

                            )
                            TimerItem("Red clay in clover",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Tacky in bamboo" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer tacky in bamboo"

                            )
                            TimerItem("Tacky in bamboo",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Heat treated in coconut" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Heat treated in coconut"

                            )
                            TimerItem("Heat treated in coconut",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Hydroponic in coconut" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Hydroponic in coconut"

                            )
                            TimerItem("Hydroponic in coconut",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "Petal in dandelion" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Petal in dandelion"

                            )
                            TimerItem("Petal in dandelion",3110400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "caustic" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("caustic")


                                }


                            }


                        }


                    }
                    "dispenser" -> {

                            Column {
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = menu
                                )


                                Row {
                                    Button(onClick = { menu = "Strawberry" }) {
                                        Text("Strawberry")
                                    }
                                    Button(onClick = { menu = "Blueberry" }) {
                                        Text("Blueberry")
                                    }

                                }
                                Row {
                                    Button(onClick = { menu = "Treat" }) {
                                        Text("Treat")
                                    }
                                    Button(onClick = { menu = "Honey" }) {
                                        Text("Honey")
                                    }
                                }
                                Row {
                                    Button(onClick = { menu = "Coconut" }) {
                                        Text("Coconut")
                                    }
                                    Button(onClick = { menu = "Glue" }) {
                                        Text("Glue")
                                    }
                                }
                                Row {
                                    Button(onClick = { menu = "Robo pass" }) {
                                        Text("Robo pass")
                                    }
                                    Button(onClick = { menu = "Ant pass" }) {
                                        Text("Ant pass")
                                    }
                                }
                                Row {
                                    Button(onClick = { menu = "Royal jelly" }) {
                                        Text("Royal jelly")
                                    }

                                }



                                Box(modifier = Modifier.fillMaxSize()) {
                                    Button(
                                        onClick = { menu = "menu" },
                                        modifier = Modifier.align(Alignment.BottomEnd)
                                    ) {
                                        Text("menu")
                                    }
                                }


                            }

                        }
                    "Strawberry" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Strawberry"

                            )
                            TimerItem("Strawberry",14400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Blueberry" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Blueberry"

                            )
                            TimerItem("Blueberry",14400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Treat" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Treat"

                            )
                            TimerItem("Treat",3600)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Honey" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Honey"

                            )
                            TimerItem("Honey",3600)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Coconut" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Coconut"

                            )
                            TimerItem("Coconut",14400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Glue" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Glue"

                            )
                            TimerItem("Glue",79200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Robo pass" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Robo pass"

                            )
                            TimerItem("Robo pass",79200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Ant pass" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Ant pass"

                            )
                            TimerItem("Ant pass",7200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "Royal jelly" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Royal jelly"

                            )
                            TimerItem("Royal jelly",79200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "dispenser" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("dispenser")


                                }


                            }


                        }


                    }
                    "beesmas" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )


                            Row {
                                Button(onClick = { menu = "Beesmas feast" }) {
                                    Text("Beesmas feast")
                                }
                                Button(onClick = { menu = "Honey wreath" }) {
                                    Text("Honey wreath")
                                }

                            }
                            Row {
                                Button(onClick = { menu = "Honeyday candle" }) {
                                    Text("Honeyday candle")
                                }
                                Button(onClick = { menu = "Onett lid art" }) {
                                    Text("Onett lid art")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Robo party cake" }) {
                                    Text("Robo party cake")
                                }
                                Button(onClick = { menu = "Samovar" }) {
                                    Text("Samovar")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Gingerbread house" }) {
                                    Text("Gingerbread house")
                                }
                                Button(onClick = { menu = "Gummy beacon" }) {
                                    Text("Gummy beacon")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Snow machine" }) {
                                    Text("Snow machine")
                                }
                                Button(onClick = { menu = "Snowbear summoner" }) {
                                    Text("Snowbear summoner")
                                    }


                            }
                            Row {
                                Button(onClick = { menu = "Stockings" }) {
                                    Text("Stockings")
                                }
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "menu" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("menu")
                                }
                            }



                        }
                    }

                        "Beesmas feast" -> {

                            Column {
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = "timer Beesmas feast"

                                )
                                TimerItem("Beesmas feast",5400)
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Button(
                                        onClick = { menu = "beesmas" },
                                        modifier = Modifier.align(Alignment.BottomEnd)
                                    ) {
                                        Text("beesmas")


                                    }


                                }


                            }


                        }
                    "Honey wreath" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Honey wreath"

                            )
                            TimerItem("Honey wreath",1800)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Honeyday candle" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Honeyday candle"

                            )
                            TimerItem("Honeyday candle",14400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Onett lid art" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Onett lid art"

                            )
                            TimerItem("Onett lid art",28800)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Robo party cake" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Robo party cake"

                            )
                            TimerItem("Robo party cake",10800)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Samovar" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Samovar"

                            )
                            TimerItem("Samovar",21600)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Gingerbread house" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Gingerbread house"

                            )
                            TimerItem("Gingerbread house",7200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Gummy beacon" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Gummy beacon"

                            )
                            TimerItem("Gummy beacon",28800)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Snow machine" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Snow machine"

                            )
                            TimerItem("Snow machine",7200)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Snowbear summoner" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Snowbear summoner"

                            )
                            TimerItem("Snowbear summoner",5400)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "Stockings" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "timer Stockings"

                            )
                            TimerItem("Stockings",3600)
                            Box(modifier = Modifier.fillMaxSize()) {
                                Button(
                                    onClick = { menu = "beesmas" },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                ) {
                                    Text("beesmas")


                                }


                            }


                        }


                    }
                    "boss" -> {

                        Column {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = menu
                            )


                            Row {
                                Button(onClick = { menu = "Coconut crab" }) {
                                    Text("Coconut crab")
                                }
                                Button(onClick = { menu = "Tunnel bear" }) {
                                    Text("Tunnel bear")
                                }

                            }
                            Row {
                                Button(onClick = { menu = "King beetle" }) {
                                    Text("King beetle")
                                }
                                Button(onClick = { menu = "Commando chick" }) {
                                    Text("Commando chick")
                                }
                            }
                            Row {
                                Button(onClick = { menu = "Stick" }) {
                                    Text("Stick")
                                }
                                Button(onClick = { menu = "Snail" }) {
                                    Text("Snail")
                                }
                            }



                        }
                    }













                }



















            }
                }
            }
        }

@Composable
fun TimerItem(nom: String, duree: Int) {
    val context = LocalContext.current


    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val finSauvegardee = prefs.getLong("fin_$nom", 0L)


    var finTimer by remember { mutableLongStateOf(finSauvegardee) }
    var estLance by remember { mutableStateOf(finSauvegardee > System.currentTimeMillis()) }
    var message by remember { mutableStateOf("$nom pret") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(estLance) {
        if (estLance) {
            while (System.currentTimeMillis() < finTimer) {
                val secondesRestantes = (finTimer - System.currentTimeMillis()) / 1000L
                val j = secondesRestantes / 86400
                val h = (secondesRestantes % 86400) / 3600
                val m = (secondesRestantes % 3600) / 60
                val s = secondesRestantes % 60

                message = "$j jours $h heures $m minutes $s secondes"
                delay(1000L.milliseconds)
            }
            estLance = false
            message = "c'est fini"
        }
    }

    Column {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp)
        )
        Button(onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if (!alarmManager.canScheduleExactAlarms()) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = "package:${context.packageName}".toUri()
                    }
                    context.startActivity(intent)
                    return@Button
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }


            val tempsFin = System.currentTimeMillis() + (duree * 1000L)
            prefs.edit {putLong("fin_$nom", tempsFin) }

            finTimer = tempsFin
            estLance = true

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("NOM_TIMER", nom)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                nom.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    finTimer,
                    pendingIntent
                )
            } catch (e: SecurityException) {
                println("ERREUR ALARME : ${e.message}")
            }
        }) {
            Text("Start $nom")
        }
        Button(
            onClick = { estLance = false },

        ) {
            Text("stop the timer")
        }
    }
    }

