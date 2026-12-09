package example

import scala.io.Source
import scala.util.{Failure, Success, Try}

import java.time.LocalDate

import io.circe.parser.decode
import io.circe.{Decoder, Json}
import io.circe.generic.semiauto.deriveDecoder

object DataLoader:
  def getPois: List[POI] =
    val data = """
[
  {
    "name": "Düsseldorf Kö",
    "lat": 51.221507,
    "lon": 6.778774
  },
  {
    "name": "Düsseldorf Nordstraßa",
    "lat": 51.238524,
    "lon": 6.779699
  },
  {
    "name": "Köln Heinzelmännchen",
    "lat": 50.938338,
    "lon": 6.959973
  },
  {
    "name": "Neuss",
    "lat": 51.198985,
    "lon": 6.692433
  }
]
""".stripMargin
    decode(data)(using Decoder[List[POI]]).toOption.get // TODO
  // def loadPois(path: String): List[POI] =
  //   val data = Source.fromFile(path).mkString
  //   decode(data)(using Decoder[List[POI]]).toOption.get // TODO

  def loadFromFile(path: String): List[Weihnachtsmarkt] =
    val data = Source.fromFile(path).mkString
    decode(data)(using Decoder[List[Weihnachtsmarkt]]).toOption.get

case class POI(name: String, lat: Double, lon: Double)

case class Weihnachtsmarkt(
    id: Int,
    name: String,
    ort: String,
    plz: PLZ,
    datum_von: MyDate,
    datum_bis: MyDate,
    lat: Double,
    lng: Double,
    url: String,
)

case class PLZ(value: String)
case class MyDate(date: LocalDate)

given Decoder[POI] = deriveDecoder[POI]

given Decoder[Weihnachtsmarkt] = deriveDecoder[Weihnachtsmarkt]

given Decoder[PLZ] = Decoder.decodeString.emapTry[PLZ] { c => Success(PLZ(c)) }

given Decoder[MyDate] = Decoder.decodeString.emapTry[MyDate] { c =>
  Try(LocalDate.parse(c)).orElse(
    if (c == "0000-00-00") then Success(LocalDate.MIN)
    else Failure(RuntimeException(s"Unknown special case '${c}'")),
  ).map(MyDate.apply)
}
