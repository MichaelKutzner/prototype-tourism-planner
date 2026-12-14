//> using dep io.circe::circe-parser::0.14.17

// package example.scripts

import scala.io.Source

import java.io.FileWriter

import io.circe.parser.parse
import io.circe.Printer
import io.circe.{Json, JsonObject}

type MärkteMap = scala.collection.mutable.Map[Bundesland, List[Json]]

@main def main =
  val sourcePath = "./weihnachtsmärkte.json"
  val märkte = parse(Source.fromFile(sourcePath).mkString).getOrElse(???).asArray.get.toList
  val marktMap = groupByBundesland(märkte)
  writeSource("./core/src/main/scala/example/generated/getWeihnachtsmärkteMap.scala", marktMap)

def groupByBundesland(weihnachtsmärkte: List[Json]) =
  val märkteByBundesland: MärkteMap = scala.collection.mutable.Map.empty[Bundesland, List[Json]]
  for
    (plz, details) <- weihnachtsmärkte.map(o => getPlz(o) -> o)
    bundesland <- bundeslandOf(plz)
  do
    märkteByBundesland += (bundesland -> (details :: märkteByBundesland.getOrElse(bundesland, List())))
  märkteByBundesland

def toMapString(märkteByBundesland: MärkteMap, indent: String = "  ") =
  val printer = Printer.noSpaces
  märkteByBundesland
    .filterNot(_._1 == Bundesland.`Außerhalb der BRD`)
    .mapValues(märkte => s"${printer.print(Json.arr(märkte*))}")
    .tapEach((bundesland, marktDetails) => if marktDetails.length > 65_000 then println(s"ERROR: Markt Details too long (${marktDetails.length} characters) for Bundesland ${bundesland}"))
    .map((bundesland, märkte) => s"Bundesland.`${bundesland.toString}` -> \"\"\"${märkte}\"\"\"")
    .mkString(s"${indent}Map(\n${indent}  ", s",\n${indent}  ", s",\n${indent})")

def writeSource(path: String, märkte: MärkteMap) =
  val writer = FileWriter(path)
  writer.write(s"""
    |package example.generated
    |
    |import io.circe.parser.parse
    |
    |import example.{Bundesland, Weihnachtsmarkt}
    |
    |def getWeihnachtsmärkteMap =
    |${toMapString(märkte, indent="  ")}
    |""".stripMargin)
  writer.close()

case class PLZ(value: String) extends Ordered[PLZ]:
  override def compare(other: PLZ) = value.compareTo(other.value)

def getPlz(o: Json): PLZ =
  PLZ(o.asObject.get("plz").get.asString.get)

case class PlzBereich(von: PLZ, bis: PLZ, bundesland: Bundesland):
  def inRange(plz: PLZ) = von <= plz && plz <= bis

def bundeslandOf(plz: PLZ): List[Bundesland] =
  plzBereiche.filter(_.inRange(plz)).map(_.bundesland)

enum Bundesland:
  case `Baden-Württemberg`
  case Bayern
  case Berlin
  case Brandenburg
  case Bremen
  case Hamburg
  case Hessen
  case `Mecklenburg-Vorpommern`
  case Niedersachsen
  case `Nordrhein-Westfalen`
  case `Rheinland-Pfalz`
  case Saarland
  case Sachsen
  case `Sachsen-Anhalt`
  case `Schleswig-Holstein`
  case Thüringen
  case `Außerhalb der BRD`

val plzBereiche = List(
  // PLZ-0
  PlzBereich(PLZ("01001"), PLZ("01936"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("01941"), PLZ("01998"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("02601"), PLZ("02999"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("03001"), PLZ("03253"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("04001"), PLZ("04579"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("04581"), PLZ("04639"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("04641"), PLZ("04889"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("04891"), PLZ("04938"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("06001"), PLZ("06548"), Bundesland.`Sachsen-Anhalt`),
  PlzBereich(PLZ("06551"), PLZ("06578"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("06601"), PLZ("06928"), Bundesland.`Sachsen-Anhalt`),
  PlzBereich(PLZ("07301"), PLZ("07919"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07919"), PLZ("07919"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07919"), PLZ("07919"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07919"), PLZ("07919"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07920"), PLZ("07950"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07951"), PLZ("07951"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07952"), PLZ("07952"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07952"), PLZ("07952"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07953"), PLZ("07980"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07982"), PLZ("07982"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07985"), PLZ("07985"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("07985"), PLZ("07985"), Bundesland.`Sachsen`),
  PlzBereich(PLZ("07985"), PLZ("07989"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("08001"), PLZ("09669"), Bundesland.`Sachsen`),

  // PLZ-1
  PlzBereich(PLZ("10001"), PLZ("14330"), Bundesland.`Berlin`),
  PlzBereich(PLZ("14401"), PLZ("14715"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("14715"), PLZ("14715"), Bundesland.`Sachsen-Anhalt`),
  PlzBereich(PLZ("14723"), PLZ("16949"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17001"), PLZ("17256"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17258"), PLZ("17258"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17258"), PLZ("17259"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17261"), PLZ("17291"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17301"), PLZ("17309"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17309"), PLZ("17309"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17309"), PLZ("17321"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17321"), PLZ("17321"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17321"), PLZ("17322"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17326"), PLZ("17326"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17328"), PLZ("17331"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17335"), PLZ("17335"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17335"), PLZ("17335"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("17337"), PLZ("17337"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("17337"), PLZ("19260"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("19271"), PLZ("19273"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("19273"), PLZ("19273"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("19273"), PLZ("19306"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("19307"), PLZ("19357"), Bundesland.`Brandenburg`),
  PlzBereich(PLZ("19357"), PLZ("19417"), Bundesland.`Mecklenburg-Vorpommern`),

  // PLZ-2
  PlzBereich(PLZ("20001"), PLZ("21037"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("21039"), PLZ("21039"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("21039"), PLZ("21170"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("21202"), PLZ("21449"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("21451"), PLZ("21521"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("21522"), PLZ("21522"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("21524"), PLZ("21529"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("21601"), PLZ("21789"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("22001"), PLZ("22113"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("22113"), PLZ("22113"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("22115"), PLZ("22143"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("22145"), PLZ("22145"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("22145"), PLZ("22145"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("22145"), PLZ("22145"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("22147"), PLZ("22786"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("22801"), PLZ("23919"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("23921"), PLZ("23999"), Bundesland.`Mecklenburg-Vorpommern`),
  PlzBereich(PLZ("24001"), PLZ("25999"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("26001"), PLZ("27478"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("27483"), PLZ("27498"), Bundesland.`Schleswig-Holstein`),
  PlzBereich(PLZ("27499"), PLZ("27499"), Bundesland.`Hamburg`),
  PlzBereich(PLZ("27501"), PLZ("27580"), Bundesland.`Bremen`),
  PlzBereich(PLZ("27607"), PLZ("27809"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("28001"), PLZ("28779"), Bundesland.`Bremen`),
  PlzBereich(PLZ("28784"), PLZ("29399"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("29401"), PLZ("29416"), Bundesland.`Sachsen-Anhalt`),
  PlzBereich(PLZ("29431"), PLZ("31868"), Bundesland.`Niedersachsen`),

  // PLZ-3
  PlzBereich(PLZ("32001"), PLZ("33829"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("34001"), PLZ("34329"), Bundesland.`Hessen`),
  PlzBereich(PLZ("34331"), PLZ("34353"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("34355"), PLZ("34355"), Bundesland.`Hessen`),
  PlzBereich(PLZ("34355"), PLZ("34355"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("34356"), PLZ("34399"), Bundesland.`Hessen`),
  PlzBereich(PLZ("34401"), PLZ("34439"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("34441"), PLZ("36399"), Bundesland.`Hessen`),
  PlzBereich(PLZ("36401"), PLZ("36469"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("37001"), PLZ("37194"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("37194"), PLZ("37195"), Bundesland.`Hessen`),
  PlzBereich(PLZ("37197"), PLZ("37199"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("37201"), PLZ("37299"), Bundesland.`Hessen`),
  PlzBereich(PLZ("37301"), PLZ("37359"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("37401"), PLZ("37649"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("37651"), PLZ("37688"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("37689"), PLZ("37691"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("37692"), PLZ("37696"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("37697"), PLZ("38479"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("38481"), PLZ("38489"), Bundesland.`Sachsen-Anhalt`),
  PlzBereich(PLZ("38501"), PLZ("38729"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("38801"), PLZ("39649"), Bundesland.`Sachsen-Anhalt`),

  // PLZ-4
  PlzBereich(PLZ("40001"), PLZ("48432"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("48442"), PLZ("48465"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("48466"), PLZ("48477"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("48478"), PLZ("48480"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("48481"), PLZ("48485"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("48486"), PLZ("48488"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("48489"), PLZ("48496"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("48497"), PLZ("48531"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("48541"), PLZ("48739"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("49001"), PLZ("49459"), Bundesland.`Niedersachsen`),
  PlzBereich(PLZ("49461"), PLZ("49549"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("49551"), PLZ("49849"), Bundesland.`Niedersachsen`),

  // PLZ-5
  PlzBereich(PLZ("50101"), PLZ("51597"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("51598"), PLZ("51598"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("51601"), PLZ("53359"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("53401"), PLZ("53579"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("53581"), PLZ("53604"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("53614"), PLZ("53619"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("53621"), PLZ("53949"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("54181"), PLZ("55239"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("55240"), PLZ("55252"), Bundesland.`Hessen`),
  PlzBereich(PLZ("55253"), PLZ("56869"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("57001"), PLZ("57489"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("57501"), PLZ("57648"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("58001"), PLZ("59966"), Bundesland.`Nordrhein-Westfalen`),
  PlzBereich(PLZ("59969"), PLZ("59969"), Bundesland.`Hessen`),
  PlzBereich(PLZ("59969"), PLZ("59969"), Bundesland.`Nordrhein-Westfalen`),

  // PLZ-6
  PlzBereich(PLZ("60001"), PLZ("63699"), Bundesland.`Hessen`),
  PlzBereich(PLZ("63701"), PLZ("63774"), Bundesland.`Bayern`),
  PlzBereich(PLZ("63776"), PLZ("63776"), Bundesland.`Hessen`),
  PlzBereich(PLZ("63776"), PLZ("63928"), Bundesland.`Bayern`),
  PlzBereich(PLZ("63928"), PLZ("63928"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("63930"), PLZ("63939"), Bundesland.`Bayern`),
  PlzBereich(PLZ("64201"), PLZ("64753"), Bundesland.`Hessen`),
  PlzBereich(PLZ("64754"), PLZ("64754"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("64754"), PLZ("65326"), Bundesland.`Hessen`),
  PlzBereich(PLZ("65326"), PLZ("65326"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("65327"), PLZ("65391"), Bundesland.`Hessen`),
  PlzBereich(PLZ("65391"), PLZ("65391"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("65392"), PLZ("65556"), Bundesland.`Hessen`),
  PlzBereich(PLZ("65558"), PLZ("65582"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("65583"), PLZ("65620"), Bundesland.`Hessen`),
  PlzBereich(PLZ("65621"), PLZ("65626"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("65627"), PLZ("65627"), Bundesland.`Hessen`),
  PlzBereich(PLZ("65629"), PLZ("65629"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("65701"), PLZ("65936"), Bundesland.`Hessen`),
  PlzBereich(PLZ("66001"), PLZ("66459"), Bundesland.`Saarland`),
  PlzBereich(PLZ("66461"), PLZ("66509"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("66511"), PLZ("66839"), Bundesland.`Saarland`),
  PlzBereich(PLZ("66841"), PLZ("67829"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("68001"), PLZ("68312"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("68501"), PLZ("68519"), Bundesland.`Hessen`),
  PlzBereich(PLZ("68520"), PLZ("68549"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("68601"), PLZ("68649"), Bundesland.`Hessen`),
  PlzBereich(PLZ("68701"), PLZ("69234"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69235"), PLZ("69239"), Bundesland.`Hessen`),
  PlzBereich(PLZ("69240"), PLZ("69429"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69430"), PLZ("69431"), Bundesland.`Hessen`),
  PlzBereich(PLZ("69434"), PLZ("69434"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69434"), PLZ("69434"), Bundesland.`Hessen`),
  PlzBereich(PLZ("69435"), PLZ("69469"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69479"), PLZ("69488"), Bundesland.`Hessen`),
  PlzBereich(PLZ("69489"), PLZ("69502"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69503"), PLZ("69509"), Bundesland.`Hessen`),
  PlzBereich(PLZ("69510"), PLZ("69514"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("69515"), PLZ("69518"), Bundesland.`Hessen`),

  // PLZ-7
  PlzBereich(PLZ("70001"), PLZ("74592"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("74594"), PLZ("74594"), Bundesland.`Bayern`),
  PlzBereich(PLZ("74594"), PLZ("76709"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("76711"), PLZ("76891"), Bundesland.`Rheinland-Pfalz`),
  PlzBereich(PLZ("77601"), PLZ("79879"), Bundesland.`Baden-Württemberg`),

  // PLZ-8
  PlzBereich(PLZ("80001"), PLZ("87490"), Bundesland.`Bayern`),
  PlzBereich(PLZ("87491"), PLZ("87491"), Bundesland.`Außerhalb der BRD`),
  PlzBereich(PLZ("87493"), PLZ("87561"), Bundesland.`Bayern`),
  PlzBereich(PLZ("87567"), PLZ("87569"), Bundesland.`Außerhalb der BRD`),
  PlzBereich(PLZ("87571"), PLZ("87789"), Bundesland.`Bayern`),
  PlzBereich(PLZ("88001"), PLZ("88099"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("88101"), PLZ("88146"), Bundesland.`Bayern`),
  PlzBereich(PLZ("88147"), PLZ("88147"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("88147"), PLZ("88179"), Bundesland.`Bayern`),
  PlzBereich(PLZ("88181"), PLZ("89079"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("89081"), PLZ("89081"), Bundesland.`Bayern`),
  PlzBereich(PLZ("89081"), PLZ("89085"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("89087"), PLZ("89087"), Bundesland.`Bayern`),
  PlzBereich(PLZ("89090"), PLZ("89198"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("89201"), PLZ("89449"), Bundesland.`Bayern`),
  PlzBereich(PLZ("89501"), PLZ("89619"), Bundesland.`Baden-Württemberg`),

  // PLZ-9
  PlzBereich(PLZ("90001"), PLZ("96489"), Bundesland.`Bayern`),
  PlzBereich(PLZ("96501"), PLZ("96529"), Bundesland.`Thüringen`),
  PlzBereich(PLZ("97001"), PLZ("97859"), Bundesland.`Bayern`),
  PlzBereich(PLZ("97861"), PLZ("97877"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("97888"), PLZ("97892"), Bundesland.`Bayern`),
  PlzBereich(PLZ("97893"), PLZ("97896"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("97896"), PLZ("97896"), Bundesland.`Bayern`),
  PlzBereich(PLZ("97897"), PLZ("97900"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("97901"), PLZ("97909"), Bundesland.`Bayern`),
  PlzBereich(PLZ("97911"), PLZ("97999"), Bundesland.`Baden-Württemberg`),
  PlzBereich(PLZ("98501"), PLZ("99998"), Bundesland.`Thüringen`)
)
