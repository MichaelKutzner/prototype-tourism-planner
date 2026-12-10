package example

import scala.concurrent.ExecutionContext.Implicits.global
import scala.util.{Failure, Success}

import example.motis.client.api.GeocodeApi
import example.motis.client.model.ModelMatch

// TODO Check + Refactor

object Geocoder:
  def resolveAddress(
      text: String,
      onResult: ModelMatch => Unit,
      onError: String => Unit,
  ): Unit =
    val backend = sttp.client4.DefaultFutureBackend()
    backend
      .send(
        GeocodeApi(Router.baseUrl).geocode(
          text = text,
          language = Some(Seq("de")),
          numResults = Some(1),
        ),
      )
      .onComplete {
        case Success(response) =>
          response.body match
            case Right(matches) if matches.nonEmpty => onResult(matches.head)
            case Right(_)    => onError("Keine Adresse gefunden")
            case Left(error) => onError(s"Geocoding: $error")
        case Failure(exception) =>
          onError(s"Geocoding fehlgeschlagen: ${exception.getMessage}")
      }
