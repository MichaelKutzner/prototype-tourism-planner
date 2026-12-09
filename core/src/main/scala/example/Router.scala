package example

import scala.util.{Try, Success, Failure}

import scala.concurrent.ExecutionContext.Implicits.global

import example.motis.client.api.RoutingApi
import example.motis.client.model.OneToManyIntermodalResponse
import cats.instances.map

object Router:
  def findDurations(one: Point, many: List[POI], action: OneToManyIntermodalResponse => Unit) =
    val backend = sttp.client4.DefaultFutureBackend()
    backend
      .send(
        RoutingApi("https://motis.routen.nrw/").oneToManyIntermodal(
          one = one.asMany,
          many = many.map(poi => Point(poi.lat, poi.lon)).asMany,
          // many = DataLoader.loadPois("data/pois.json").map(poi => Point(poi.lat, poi.lon)).asMany,
          // many = List(Point(51.451480, 7.014658)).asMany,
        ),
      )
      .onComplete(_ match
        case Success(value) =>
          value.body match
            case Right(value) => action(value)
            case Left(error)  => println(s"Request failed: ${error}")
        case Failure(exception) => println(s"An error occured: ${exception}"),
      )

case class Point(lat: Double, lon: Double):
  def asMany = s"${lat.toString};${lon.toString}"

extension (l: List[Point]) def asMany = List(l.map(_.asMany).mkString(","))
